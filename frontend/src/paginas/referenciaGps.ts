export type Sede = { nome: string; lat: number; lon: number };
export function lerSedes(csv: string): Sede[] {
  return csv
    .trim()
    .split('\n')
    .map((l) => {
      const [x, y, nome] = l.split(';');
      return { nome, lat: Number(x), lon: Number(y) };
    });
}
const rad = Math.PI / 180;
export function referenciaGps(lat: number, lon: number, sedes: Sede[]) {
  let melhor = Infinity;
  let nome = '';
  const cos = Math.cos(lat * rad);
  for (const s of sedes) {
    if (Math.abs(s.lat - lat) > 1) continue;
    const a =
      Math.sin(((s.lat - lat) * rad) / 2) ** 2 +
      cos * Math.cos(s.lat * rad) * Math.sin(((s.lon - lon) * rad) / 2) ** 2;
    if (a < melhor) {
      melhor = a;
      nome = s.nome;
    }
  }
  const km = 12742 * Math.asin(Math.sqrt(melhor));
  if (!nome || !Number.isFinite(km) || km > 100) return null;
  return {
    nome,
    distancia: km < 1 ? 'a menos de 1 km da sede' : 'a cerca de ' + Math.round(km) + ' km da sede',
  };
}
