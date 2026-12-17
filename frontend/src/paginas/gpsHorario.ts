export const HORA = 3600000;
export function agendarGps(primeiro: number, enviar: () => void) {
  let proximo = primeiro;
  let timer: ReturnType<typeof setTimeout>;
  function verificar() {
    clearTimeout(timer);
    if (document.visibilityState !== 'visible') return;
    const agora = Date.now();
    if (agora >= proximo) {
      proximo = agora + HORA;
      enviar();
    }
    timer = setTimeout(verificar, Math.max(1, proximo - Date.now()));
  }
  document.addEventListener('visibilitychange', verificar);
  window.addEventListener('pageshow', verificar);
  verificar();
  return () => {
    clearTimeout(timer);
    document.removeEventListener('visibilitychange', verificar);
    window.removeEventListener('pageshow', verificar);
  };
}
