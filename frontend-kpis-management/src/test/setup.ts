import '@testing-library/jest-dom';

// jsdom no trae ResizeObserver; Headless UI lo usa al cerrar Listbox/Menu
globalThis.ResizeObserver ??= class { observe() {} unobserve() {} disconnect() {} };
