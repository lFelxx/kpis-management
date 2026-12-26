export type Confidence = 'low' | 'medium' | 'high';

/** Las cifras de proyección son null cuando falta el ML de alguna tienda (nunca se muestran como 0). */
export interface Totals {
  sales: number;
  goalToDate: number;
  achievementPct: number;
  projectedSales?: number | null;
  monthGoal?: number | null;
  projectedAchievementPct?: number | null;
  confidence?: Confidence | null;
  storesWithoutProjection: number;
}

export interface StoreOverview {
  storeId: number;
  storeName: string;
  zoneId: number | null;
  zoneName: string | null;
  totals: Totals;
  riskLevel?: 'low' | 'medium' | 'high' | null;
  commissionThresholdPct: number;
}

export interface ZoneOverview {
  zoneId: number | null;
  zoneName: string;
  totals: Totals;
  bestStore?: { storeId: number; storeName: string; achievementPct: number } | null;
  bestAdviser?: { adviserId: number; adviserName: string; storeId: number; storeName: string; totalSales: number; goalAchievement: number } | null;
  topProduct?: { sku: string; qty: number } | null;
}

export interface Overview {
  year: number;
  month: number;
  cutoffDate: string;
  company: Totals;
  zones: ZoneOverview[];
  storeRanking: StoreOverview[];
  atRiskStores: StoreOverview[];
}

export interface OverviewFilter {
  year: number;
  month: number;
  cutoffDate: string;
  zoneId?: number;
}

export interface OverviewExport {
  blob: Blob;
  filename: string | null;
}
