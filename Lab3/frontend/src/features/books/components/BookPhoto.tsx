import React, { useEffect, useRef, useState } from 'react';
import { IonButton, IonIcon, IonSpinner, IonText } from '@ionic/react';
import { cameraOutline, imagesOutline } from 'ionicons/icons';
import { Camera, MediaResult, MediaTypeSelection } from '@capacitor/camera';
import { Book } from '../book.types';
import { usePhotoSrc } from '../usePhotoSrc';
import { base64FromWebPath, newPhotoName, savePhoto } from '../../../services/photoStorage';
import { popIn } from '../../../theme/animations';
import './BookPhoto.css';

interface Props {
    book: Book;
    onChange: (book: Book) => void;
}

const SIZE = { quality: 70, targetWidth: 1024, targetHeight: 1024, correctOrientation: true };

const isCancel = (e: unknown) => /cancel/i.test(e instanceof Error ? e.message : String(e));

/**
 * Takes / picks the photo of a book and saves it on the device right away.
 * The upload happens later, when the book is saved (see saveBook / syncPending), because a new
 * or offline-created book has no server id yet. The file name does not depend on the id.
 * Replaced / discarded photos are removed by the page (usePhotoCleanup), which knows if the book was saved.
 */
const BookPhoto: React.FC<Props> = ({ book, onChange }) => {
    const src = usePhotoSrc(book.photo);
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState<string>();
    const imgRef = useRef<HTMLImageElement>(null);

    useEffect(() => {
        if (src && imgRef.current) void popIn(imgRef.current).play();
    }, [src]);

    const acquire = async (get: () => Promise<MediaResult | undefined>) => {
        setError(undefined);
        setBusy(true);
        try {
            const media = await get();
            if (!media?.webPath) return;
            const fileName = newPhotoName();
            await savePhoto(fileName, await base64FromWebPath(media.webPath));
            onChange({ ...book, photo: fileName, photoPending: true });
        } catch (e) {
            if (!isCancel(e)) setError(e instanceof Error ? e.message : 'Could not get the photo');
        } finally {
            setBusy(false);
        }
    };

    const takePhoto = () => acquire(() => Camera.takePhoto(SIZE));
    const choosePhoto = () => acquire(async () =>
        (await Camera.chooseFromGallery({ ...SIZE, mediaType: MediaTypeSelection.Photo, limit: 1 })).results[0]);

    return (
        <div className="book-photo">
            <div className="book-photo__frame">
                {busy && <IonSpinner />}
                {!busy && src && <img ref={imgRef} className="book-photo__img" src={src} alt={`Photo of ${book.title || 'the book'}`} />}
                {!busy && !src && <IonIcon className="book-photo__placeholder" icon={cameraOutline} />}
            </div>
            <div className="book-photo__actions">
                <IonButton size="small" onClick={takePhoto} disabled={busy}>
                    <IonIcon slot="start" icon={cameraOutline} />
                    {book.photo ? 'Retake' : 'Take photo'}
                </IonButton>
                <IonButton size="small" fill="outline" onClick={choosePhoto} disabled={busy}>
                    <IonIcon slot="start" icon={imagesOutline} />
                    Gallery
                </IonButton>
            </div>
            {book.photoPending && <IonText color="medium"><small>Photo saved on this device - uploaded when you save</small></IonText>}
            {error && <IonText color="danger"><small>{error}</small></IonText>}
        </div>
    );
};

export default BookPhoto;
