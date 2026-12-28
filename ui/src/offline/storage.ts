/** Returns what was stored on this device, or null when there is nothing. */
export function readStored<T>(key: string): T | null {
    try {
        const value = localStorage.getItem(key);
        return value === null ? null : (JSON.parse(value) as T);
    } catch (error) {
        console.error(`Failed to read ${key} from this device:`, error);
        return null;
    }
}

/** Stores a value on this device. The app also works without it, for example when the storage is full. */
export function store(key: string, value: unknown) {
    try {
        localStorage.setItem(key, JSON.stringify(value));
    } catch (error) {
        console.error(`Failed to store ${key} on this device:`, error);
    }
}
