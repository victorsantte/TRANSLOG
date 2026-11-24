import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { lazy, Suspense, useState } from 'react';
import { BrowserRouter, Route, Routes } from 'react-router';

const FundacaoDev = import.meta.env.DEV
  ? lazy(() => import('../paginas/FundacaoDev').then((modulo) => ({ default: modulo.FundacaoDev })))
  : null;

const cliente = new QueryClient();

export function App() {
  return (
    <QueryClientProvider client={cliente}>
      <BrowserRouter>
        <Routes>
          <Route path="/" element={<InicioFundacao />} />
          {FundacaoDev ? (
            <Route
              path="/_dev/componentes"
              element={
                <Suspense fallback={null}>
                  <FundacaoDev />
                </Suspense>
              }
            />
          ) : null}
        </Routes>
      </BrowserRouter>
    </QueryClientProvider>
  );
}

function InicioFundacao() {
  const [nota] = useState('Fundação pronta. As telas de negócio começam nas próximas etapas.');
  return <p>{nota}</p>;
}
