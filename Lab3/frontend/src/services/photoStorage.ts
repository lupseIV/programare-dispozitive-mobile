import { Directory, Filesystem } from '@capacitor/filesystem';

// Photos live in the app's private data directory (IndexedDB when running in a browser).
// Only the file name is kept on the Book, never the image itself: base64 images would
// quickly fill the localStorage quota used by the offline cache.
const DIR = Directory.Data;
const path = (fileName: string) => `photos/${fileName}`;

// crypto.randomUUID only exists on https / localhost; getRandomValues works everywhere (e.g. http://<LAN ip>)
function uuid(): string {
    if (typeof crypto.randomUUID === 'function') return crypto.randomUUID();
    const b = crypto.getRandomValues(new Uint8Array(16));
    b[6] = (b[6] & 0x0f) | 0x40; // version 4
    b[8] = (b[8] & 0x3f) | 0x80; // variant
    const h = [...b].map(x => x.toString(16).padStart(2, '0')).join('');
    return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
}

/** the backend accepts exactly this shape: <uuid>.jpg */
export const newPhotoName = () => `${uuid()}.jpg`;

const blobToBase64 = (blob: Blob) =>
    new Promise<string>((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(String(reader.result).split(',')[1] ?? '');
        reader.onerror = () => reject(reader.error);
        reader.readAsDataURL(blob);
    });

/** reads an image the camera plugin returned (its webPath) as base64 */
export async function base64FromWebPath(webPath: string): Promise<string> {
    const res = await fetch(webPath);
    return blobToBase64(await res.blob());
}

export async function savePhoto(fileName: string, base64: string): Promise<void> {
    await Filesystem.writeFile({ path: path(fileName), data: base64, directory: DIR, recursive: true });
}

/** the photo as base64, or undefined when it is not stored on this device */
export async function readPhotoBase64(fileName: string): Promise<string | undefined> {
    try {
        const { data } = await Filesystem.readFile({ path: path(fileName), directory: DIR });
        return typeof data === 'string' ? data : blobToBase64(data);
    } catch {
        return undefined;
    }
}

/** a value usable as <img src>, or undefined when the photo is not stored on this device */
export async function loadPhoto(fileName: string): Promise<string | undefined> {
    const base64 = await readPhotoBase64(fileName);
    return base64 ? `data:image/jpeg;base64,${base64}` : undefined;
}

export async function deletePhoto(fileName?: string): Promise<void> {
    if (!fileName) return;
    try {
        await Filesystem.deleteFile({ path: path(fileName), directory: DIR });
    } catch {
        // already gone
    }
}
