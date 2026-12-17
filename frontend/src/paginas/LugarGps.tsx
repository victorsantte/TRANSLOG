import { useState, useEffect, useMemo } from 'react';
import { lerSedes, referenciaGps, type Sede } from './referenciaGps';
let base: Promise<Sede[]> | undefined;
function carregar() {
  return (base ??= import('./sedes.csv?raw')
    .then((m) => lerSedes(m.default))
    .catch(() => {
      base = undefined;
      return [];
    }));
}
export function LugarGps({ latitude, longitude }: { latitude: number; longitude: number }) {
  const [sedes, setSedes] = useState<Sede[]>();
  useEffect(() => {
    let vivo = true;
    void carregar().then((dados) => {
      if (vivo) setSedes(dados);
    });
    return () => {
      vivo = false;
    };
  }, []);
  const local = useMemo(
    () => sedes && referenciaGps(latitude, longitude, sedes),
    [latitude, longitude, sedes],
  );
  const coords = latitude.toFixed(6) + ', ' + longitude.toFixed(6);
  return (
    <div>
      {local ? (
        <p>
          <strong>{local.nome}</strong> · {local.distancia}
        </p>
      ) : (
        <p>{sedes ? 'Sem referência próxima · ' + coords : 'Identificando local…'}</p>
      )}
      <a
        href={`https://www.openstreetmap.org/?mlat=${latitude}&mlon=${longitude}#map=16/${latitude}/${longitude}`}
        target="_blank"
        rel="noreferrer"
      >
        Abrir posição no mapa
      </a>
      {local && (
        <details>
          <summary>Coordenadas</summary>
          {coords}
        </details>
      )}
    </div>
  );
}
