import React, { useState } from 'react';
import {
    IonButton, IonButtons, IonContent, IonHeader, IonModal, IonSpinner, IonTitle, IonToolbar,
} from '@ionic/react';
import { latLngBounds } from 'leaflet';
import { MapContainer, Marker, Popup, TileLayer } from 'react-leaflet';
import { Book, hasLocation } from '../book.types';
import { DEFAULT_CENTER, TILE_ATTRIBUTION, TILE_URL } from '../../../components/map/leafletSetup';
import { modalEnter, modalLeave } from '../../../theme/animations';
import '../../../components/map/Map.css';

interface Props {
    isOpen: boolean;
    title: string;
    books: Book[];
    onClose: () => void;
    /** when set, a book's title in its popup opens that book */
    onSelect?: (book: Book) => void;
}

/** read-only map showing where one or more books are */
const BookMap: React.FC<Props> = ({ isOpen, title, books, onClose, onSelect }) => {
    const [ready, setReady] = useState(false); // see MapPicker: create the map once the modal is open
    const located = books.filter(hasLocation);

    const view = located.length > 1
        ? { bounds: latLngBounds(located.map(b => [b.lat, b.lng] as [number, number])).pad(0.2) }
        : { center: located[0] ? [located[0].lat, located[0].lng] as [number, number] : DEFAULT_CENTER, zoom: 15 };

    return (
        <IonModal isOpen={isOpen} onDidPresent={() => setReady(true)}
                  onDidDismiss={() => { setReady(false); onClose(); }}
                  enterAnimation={modalEnter} leaveAnimation={modalLeave}>
            <IonHeader>
                <IonToolbar>
                    <IonTitle>{title}</IonTitle>
                    <IonButtons slot="end">
                        <IonButton onClick={onClose}>Close</IonButton>
                    </IonButtons>
                </IonToolbar>
            </IonHeader>
            <IonContent scrollY={false}>
                {ready ? (
                    <MapContainer className="map-modal__map" {...view}>
                        <TileLayer url={TILE_URL} attribution={TILE_ATTRIBUTION} />
                        {located.map(b => (
                            <Marker key={b.id} position={[b.lat, b.lng]}>
                                <Popup>
                                    <div
                                        className="map-modal__popup-title"
                                        role={onSelect ? 'link' : undefined}
                                        onClick={() => onSelect?.(b)}
                                    >
                                        {b.title}
                                    </div>
                                    {b.author}
                                </Popup>
                            </Marker>
                        ))}
                    </MapContainer>
                ) : (
                    <div className="map-modal__loading"><IonSpinner /></div>
                )}
                {ready && located.length === 0 && <div className="map-modal__hint">No books with a location</div>}
            </IonContent>
        </IonModal>
    );
};

export default BookMap;
