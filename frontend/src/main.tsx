import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { App } from './app/App';
import { diagnosticoLigado, instalarDiagnostico } from './diagnostico/eventos';
import './estilos/global.css';

if (diagnosticoLigado()) instalarDiagnostico();

const raiz = document.getElementById('raiz');
if (!raiz) throw new Error('Elemento raiz ausente');

createRoot(raiz).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
