import { Suspense, useEffect, useState } from "react";
import { Navigate, Route, Routes } from "react-router-dom";
import { CarregadorPagina } from "@/app/rotas/guardasDeRota";
import {
  PaginaAudicoesLouvor,
  PaginaLogin,
} from "@/app/rotas/paginasCarregadas";
import { audicaoService as servicoAudicao } from "@/services/audicaoService";

function RotaAudicoesPublica() {
  const [carregando, definirCarregando] = useState(true);
  const [inscricoesAbertas, definirInscricoesAbertas] = useState(false);

  useEffect(() => {
    servicoAudicao
      .getRegistrationStatus()
      .then(definirInscricoesAbertas)
      .finally(() => definirCarregando(false));
  }, []);

  if (carregando) return <CarregadorPagina />;

  return inscricoesAbertas ? (
    <PaginaAudicoesLouvor />
  ) : (
    <Navigate to="/login" replace />
  );
}

export function RotasPublicas() {
  return (
    <Suspense fallback={<CarregadorPagina />}>
      <Routes>
        <Route path="/" element={<Navigate to="/login" replace />} />
        <Route path="/login" element={<PaginaLogin />} />
        <Route path="/audicoes-louvor" element={<RotaAudicoesPublica />} />
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    </Suspense>
  );
}
