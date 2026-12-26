package com.fcastro.backend_kpis_management.services;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.fcastro.backend_kpis_management.exceptions.BusinessException;
import com.fcastro.backend_kpis_management.exceptions.ResourceNotFoundException;
import com.fcastro.backend_kpis_management.model.dto.admin.StoreRequest;
import com.fcastro.backend_kpis_management.model.dto.admin.StoreResponse;
import com.fcastro.backend_kpis_management.model.dto.admin.ZoneRequest;
import com.fcastro.backend_kpis_management.model.dto.admin.ZoneResponse;
import com.fcastro.backend_kpis_management.model.entities.Store;
import com.fcastro.backend_kpis_management.model.entities.Zone;
import com.fcastro.backend_kpis_management.model.enums.EntityStatus;
import com.fcastro.backend_kpis_management.repositories.StoreRepository;
import com.fcastro.backend_kpis_management.repositories.ZoneRepository;
import com.fcastro.backend_kpis_management.security.StoreAccessService;
import com.fcastro.backend_kpis_management.services.impl.UserDetailsImpl;

import lombok.RequiredArgsConstructor;

/**
 * Zonas y tiendas: CRUD de plataforma (STORES_MANAGE, sin filtro de tienda, §6.4) y lecturas STORES_VIEW
 * filtradas por las tiendas visibles. Borrar = pasar a INACTIVE: asesores, usuarios y datos cuelgan de ellas.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class StoreCatalogService {

    private static final Sort BY_NAME = Sort.by("name");

    private final ZoneRepository zoneRepository;
    private final StoreRepository storeRepository;
    private final StoreAccessService storeAccess;

    // ─── Zonas ───────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<ZoneResponse> listZones() {
        return zoneRepository.findAll(BY_NAME).stream().map(StoreCatalogService::toResponse).toList();
    }

    public ZoneResponse createZone(ZoneRequest req) {
        Zone zone = new Zone();
        return toResponse(saveZone(zone, req));
    }

    public ZoneResponse updateZone(Long id, ZoneRequest req) {
        return toResponse(saveZone(zone(id), req));
    }

    public void deactivateZone(Long id) {
        zone(id).setStatus(EntityStatus.INACTIVE);
    }

    private Zone saveZone(Zone zone, ZoneRequest req) {
        String name = req.name().trim();
        conflictIf(taken(zoneRepository.findByName(name), zone.getId(), Zone::getId), "Ya existe una zona con ese nombre");
        zone.setName(name);
        if (req.status() != null) zone.setStatus(req.status());
        return zoneRepository.save(zone);
    }

    // ─── Tiendas ─────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<StoreResponse> listStores() {
        return storeRepository.findAll(BY_NAME).stream().map(StoreResponse::of).toList();
    }

    public StoreResponse createStore(StoreRequest req) {
        return StoreResponse.of(saveStore(new Store(), req));
    }

    public StoreResponse updateStore(Long id, StoreRequest req) {
        return StoreResponse.of(saveStore(store(id), req));
    }

    public void deactivateStore(Long id) {
        store(id).setStatus(EntityStatus.INACTIVE);
    }

    private Store saveStore(Store store, StoreRequest req) {
        String code = req.code().trim();
        String name = req.name().trim();
        conflictIf(taken(storeRepository.findByCode(code), store.getId(), Store::getId), "Ya existe una tienda con ese código");
        conflictIf(taken(storeRepository.findByName(name), store.getId(), Store::getId), "Ya existe una tienda con ese nombre");
        store.setZone(zoneRepository.findById(req.zoneId())
                .orElseThrow(() -> new BusinessException("Zona inexistente: " + req.zoneId())));
        store.setCode(code);
        store.setName(name);
        store.setCommissionThresholdPct(req.commissionThresholdPct());
        // Las coordenadas van juntas: media ubicación no sirve para el mapa
        if ((req.latitude() == null) != (req.longitude() == null)) throw new BusinessException("Indica latitud y longitud, o ninguna");
        store.setLatitude(req.latitude());
        store.setLongitude(req.longitude());
        if (req.status() != null) store.setStatus(req.status());
        return storeRepository.save(store);
    }

    // ─── Lecturas STORES_VIEW ────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<StoreResponse> visibleStores(UserDetailsImpl user) {
        return storeRepository.findAllById(storeAccess.visibleStoreIds(user)).stream()
                .sorted(Comparator.comparing(Store::getName))
                .map(StoreResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public List<ZoneResponse> visibleZones(UserDetailsImpl user) {
        return storeRepository.findAllById(storeAccess.visibleStoreIds(user)).stream()
                .map(Store::getZone).distinct()
                .sorted(Comparator.comparing(Zone::getName))
                .map(StoreCatalogService::toResponse).toList();
    }

    // ─── helpers ─────────────────────────────────────────────────────────────

    private Zone zone(Long id) {
        return zoneRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Zona no encontrada: " + id));
    }

    private Store store(Long id) {
        return storeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Tienda no encontrada: " + id));
    }

    /** ¿El valor único ya lo usa otra fila distinta de la que se edita? */
    static <T> boolean taken(Optional<T> existing, Long selfId, java.util.function.Function<T, Long> id) {
        return existing.filter(e -> !Objects.equals(id.apply(e), selfId)).isPresent();
    }

    static void conflictIf(boolean conflict, String message) {
        if (conflict) throw new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private static ZoneResponse toResponse(Zone z) {
        return new ZoneResponse(z.getId(), z.getName(), z.getStatus());
    }
}
