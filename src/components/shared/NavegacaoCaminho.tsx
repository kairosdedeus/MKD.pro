import { ChevronRight, Home } from "lucide-react";
import { Link, useLocation } from "react-router-dom";

const ROTULOS_ROTAS: Record<string, string> = {
  gerencial: "Gerencial",
  usuarios: "Usuários",
  equipes: "Equipes",
  musicas: "Músicas",
  louvor: "Louvor",
};

export function NavegacaoCaminho() {
  const { pathname: caminhoAtual } = useLocation();
  const segmentos = caminhoAtual.split("/").filter(Boolean);

  if (segmentos.length <= 1) return null;

  const caminhos = segmentos.map((segmento, indice) => ({
    rotulo:
      ROTULOS_ROTAS[segmento] ||
      segmento.charAt(0).toUpperCase() + segmento.slice(1),
    rota: `/${segmentos.slice(0, indice + 1).join("/")}`,
    ehUltimo: indice === segmentos.length - 1,
  }));

  return (
    <nav className="flex items-center gap-1 border-b border-border bg-muted/30 px-6 py-2 text-sm text-muted-foreground">
      <Link
        to="/gerencial"
        className="flex items-center transition-colors hover:text-primary"
      >
        <Home className="h-3.5 w-3.5" />
      </Link>
      {caminhos.map((caminho) => (
        <span key={caminho.rota} className="flex items-center gap-1">
          <ChevronRight className="h-3.5 w-3.5 text-border" />
          {caminho.ehUltimo ? (
            <span className="font-medium text-foreground">{caminho.rotulo}</span>
          ) : (
            <Link
              to={caminho.rota}
              className="transition-colors hover:text-primary"
            >
              {caminho.rotulo}
            </Link>
          )}
        </span>
      ))}
    </nav>
  );
}
