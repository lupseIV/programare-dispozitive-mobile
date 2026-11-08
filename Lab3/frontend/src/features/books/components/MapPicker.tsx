import React, { useState } from 'react';
import {
    IonButton, IonButtons, IonContent, IonHeader, IonIcon, IonModal, IonSpinner, IonTitle, IonToolbar,
} from '@ionic/react';
import { locateOutline } from 'ionicons/icons';
import { Geolocation } from '@capacitor/geolocation';
import type { Map as LeafletMap } from 'leaflet';
import { MapContainer, Marker, TileLayer, useMapEvents } from 'react-leaflet';
import { DEFAULT_CENTER, TILE_ATTRIBUTION, TILE_URL } from '../../../components/map/leafletSetup';
import { modalEnter, modalLeave } from '../../../theme/animations';
import '../../../components/map/Map.css';

type LatLng = [number, number];

interface Props {
    isOpen: boolean;
    initial?: LatLng;
    onPick: (lat: number, lng: number) => void;
    onClose: () => void;
}

async function currentPosition(): Promise<LatLng | undefined> {
    try {
        const { coords } = await Geolocation.getCurrentPosition({ enableHighAccuracy: true, timeout: 8000 });
        return [coords.latitude, coords.longitude];
    } catch {
        return undefined; // permission denied / no GPS: the caller falls back to a default
    }
}

/** moves the marker wherever the user taps */
const ClickToPlace: React.FC<{ onPlace: (p: LatLng) => void }> = ({ onPlace }) => {
    useMapEvents({ click: e => onPlace([e.latlng.lat, e.latlng.lng]) });
    return null;
};

/** modal map where the user taps to choose the location of a book */
const MapPicker: React.FC<Props> = ({ isOpen, initial, onPick, onClose }) => {
    const [center, setCenter] = useState<LatLng>();
    const [marker, setMarker] = useState<LatLng | undefined>(initial);
    const [map, setMap] = useState<LeafletMap | null>(null);
    const [locating, setLocating] = useState(false);

    // build the map only after the modal finished opening: Leaflet measures its container
    // when it is created, and during the open animation the size is still wrong (grey tiles)
    const presented = async () => {
        setMarker(initial);
        setCenter(initial ?? (await currentPosition()) ?? DEFAULT_CENTER);
    };
    const dismissed = () => {
        setCenter(undefined);
        onClose();
    };

    const locate = async () => {
        setLocating(true);
        const pos = await currentPosition();
        setLocating(false);
        if (!pos) return;
        setMarker(pos);
        map?.flyTo(pos, 16);
    };

    return (
        <IonModal isOpen={isOpen} onDidPresent={presented} onDidDismiss={dismissed}
                  enterAnimation={modalEnter} leaveAnimation={modalLeave}>
            <IonHeader>
                <IonToolbar>
                    <IonButtons slot="start">
                        <IonButton onClick={onClose}>Cancel</IonButton>
                    </IonButtons>
                    <IonTitle>Pick location</IonTitle>
                    <IonButtons slot="end">
                        <IonButton strong disabled={!marker} onClick={() => { if (marker) onPick(marker[0], marker[1]); }}>
                            Done
                        </IonButton>
                    </IonButtons>
                </IonToolbar>
            </IonHeader>
            <IonContent scrollY={false}>
                {center ? (
                    <>
                        <MapContainer ref={setMap} className="map-modal__map" center={center} zoom={initial ? 15 : 13}>
                            <TileLayer url={TILE_URL} attribution={TILE_ATTRIBUTION} />
                            <ClickToPlace onPlace={setMarker} />
                            {marker && (
                                <Marker
                                    position={marker}
                                    draggable
                                    eventHandlers={{
                                        dragend: e => {
                                            const p = e.target.getLatLng();
                                            setMarker([p.lat, p.lng]);
                                        },
                                    }}
                                />
                            )}
                        </MapContainer>
                        <IonButton className="map-modal__locate" onClick={locate} disabled={locating}
                                   aria-label="Use my location">
                            {locating ? <IonSpinner name="dots" /> : <IonIcon slot="icon-only" icon={locateOutline} />}
                        </IonButton>
                        <div className="map-modal__hint">Tap the map to place the book</div>
                    </>
                ) : (
                    <div className="map-modal__loading"><IonSpinner /></div>
                )}
            </IonContent>
        </IonModal>
    );
};

export default MapPicker;
