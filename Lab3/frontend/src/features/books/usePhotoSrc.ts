import { useEffect, useState } from 'react';
import { UPLOADS_URL } from '../../config/env';
import { loadPhoto } from '../../services/photoStorage';

/** image source for a photo: the copy saved on this device, otherwise the uploaded one */
export function usePhotoSrc(photo?: string): string | undefined {
    const [src, setSrc] = useState<string>();

    useEffect(() => {
        let cancelled = false;
        setSrc(undefined);
        if (!photo) return;
        loadPhoto(photo).then(local => {
            if (!cancelled) setSrc(local ?? `${UPLOADS_URL}/${photo}`);
        });
        return () => { cancelled = true; };
    }, [photo]);

    return src;
}
