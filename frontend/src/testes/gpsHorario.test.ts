import { test, expect, vi } from 'vitest';
import { agendarGps, HORA } from '../paginas/gpsHorario';
test('envia por hora, retoma uma vez após suspensão e para ao desligar', () => {
  vi.useFakeTimers();
  const estado = vi.spyOn(document, 'visibilityState', 'get').mockReturnValue('visible');
  const enviar = vi.fn();
  const parar = agendarGps(Date.now() + HORA, enviar);
  try {
    vi.advanceTimersByTime(HORA - 1);
    expect(enviar).not.toHaveBeenCalled();
    vi.advanceTimersByTime(1);
    expect(enviar).toHaveBeenCalledTimes(1);
    estado.mockReturnValue('hidden');
    document.dispatchEvent(new Event('visibilitychange'));
    vi.advanceTimersByTime(3 * HORA);
    expect(enviar).toHaveBeenCalledTimes(1);
    estado.mockReturnValue('visible');
    document.dispatchEvent(new Event('visibilitychange'));
    window.dispatchEvent(new Event('pageshow'));
    expect(enviar).toHaveBeenCalledTimes(2);
    parar();
    vi.advanceTimersByTime(HORA);
    expect(enviar).toHaveBeenCalledTimes(2);
  } finally {
    parar();
    estado.mockRestore();
    vi.useRealTimers();
  }
});
