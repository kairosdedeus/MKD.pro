import { useState } from "react";
import { NavLink } from "react-router-dom";
import {
  LayoutDashboard,
  Menu,
  Mic2,
  Music2,
  UserPlus,
  UsersRound,
  X,
} from "lucide-react";
import { Button as Botao } from "@/components/ui/button";
import { useTeams as usarEquipes } from "@/hooks/useTeams";
import { cn } from "@/lib/utils";
import {
  isAnyLeader as ehAlgumaLideranca,
  isGerencial as ehGerencial,
} from "@/lib/permissions";
import { useAuthStore as usarArmazenamentoAutenticacao } from "@/stores/authStore";

const ITENS_GERENCIAIS = [
  { nome: "Painel", rota: "/gerencial", icone: LayoutDashboard },
  { nome: "Usuários", rota: "/gerencial/usuarios", icone: UserPlus },
  { nome: "Equipes", rota: "/gerencial/equipes", icone: UsersRound },
  { nome: "Músicas", rota: "/gerencial/musicas", icone: Music2 },
  { nome: "Audições", rota: "/gerencial/audicoes", icone: Mic2 },
];

interface PropriedadesConteudoBarraLateral {
  aoFechar?: () => void;
}

function ConteudoBarraLateral({
  aoFechar,
}: PropriedadesConteudoBarraLateral) {
  const { user: usuario, profiles: perfis } = usarArmazenamentoAutenticacao();
  const { teams: equipes } = usarEquipes();

  const ehUsuarioGerencial = ehGerencial(perfis);
  const podeAcessarUsuarios = ehAlgumaLideranca(perfis);
  const possuiPerfilLouvor = perfis.some((perfil) =>
    ["lider_louvor", "membro_louvor"].includes(perfil.codigo),
  );
  const participaDoLouvor = (equipes as any[]).some(
    (equipe: any) =>
      equipe.team_type?.codigo === "louvor" &&
      (equipe.members || []).some((membro: any) => membro.user_id === usuario?.id),
  );
  const podeAcessarMusicas =
    ehUsuarioGerencial || (possuiPerfilLouvor && participaDoLouvor);
  const itensGerenciaisVisiveis = ITENS_GERENCIAIS.filter((item) => {
    if (ehUsuarioGerencial) return true;
    return item.rota === "/gerencial/usuarios";
  });

  return (
    <div className="sidebar-bg flex h-full flex-col border-r">
      <div className="flex flex-shrink-0 items-center justify-between px-4 pb-4 pt-5">
        <div>
          <h1 className="text-lg font-bold text-foreground">Escalas</h1>
          <p
            className="text-xs font-medium"
            style={{ color: "hsl(var(--primary))" }}
          >
            Ministeriais
          </p>
        </div>
        {aoFechar && (
          <Botao
            variant="ghost"
            size="icon"
            onClick={aoFechar}
            className="md:hidden"
          >
            <X className="h-5 w-5" />
          </Botao>
        )}
      </div>

      <nav className="flex-1 space-y-4 overflow-y-auto px-3 pb-4">
        {podeAcessarUsuarios && itensGerenciaisVisiveis.length > 0 && (
          <div>
            <h3
              className="mb-1 px-2 text-[10px] font-semibold uppercase tracking-widest"
              style={{ color: "hsl(var(--sidebar-text))" }}
            >
              Gerencial
            </h3>
            <div className="space-y-0.5">
              {itensGerenciaisVisiveis.map((item) => (
                <NavLink
                  key={item.nome}
                  to={item.rota}
                  end={item.rota === "/gerencial"}
                  onClick={aoFechar}
                  className={({ isActive: estaAtiva }) =>
                    cn(
                      "flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-all",
                      estaAtiva
                        ? "bg-[hsl(var(--sidebar-active-bg))] font-semibold text-[hsl(var(--sidebar-active-text))]"
                        : "text-[hsl(var(--sidebar-text))] hover:bg-accent hover:text-foreground",
                    )
                  }
                >
                  <item.icone className="h-5 w-5 flex-shrink-0" />
                  {item.nome}
                </NavLink>
              ))}
            </div>
          </div>
        )}

        {!ehUsuarioGerencial && podeAcessarMusicas && (
          <div>
            <h3
              className="mb-1 px-2 text-[10px] font-semibold uppercase tracking-widest"
              style={{ color: "hsl(var(--sidebar-text))" }}
            >
              Louvor
            </h3>
            <div className="space-y-0.5">
              <NavLink
                to="/musicas"
                onClick={aoFechar}
                className={({ isActive: estaAtiva }) =>
                  cn(
                    "flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-all",
                    estaAtiva
                      ? "bg-[hsl(var(--sidebar-active-bg))] font-semibold text-[hsl(var(--sidebar-active-text))]"
                      : "text-[hsl(var(--sidebar-text))] hover:bg-accent hover:text-foreground",
                  )
                }
              >
                <Music2 className="h-4 w-4 flex-shrink-0" />
                Músicas
              </NavLink>
            </div>
          </div>
        )}
      </nav>

      <div className="flex-shrink-0 border-t border-[hsl(var(--sidebar-border))] px-4 py-3">
        <p className="text-[11px]" style={{ color: "hsl(var(--sidebar-text))" }}>
          MKD.pro © 2026
        </p>
      </div>
    </div>
  );
}

export function BarraLateral() {
  const [menuMovelAberto, definirMenuMovelAberto] = useState(false);

  return (
    <>
      <div className="hidden md:flex md:w-56 md:flex-shrink-0 md:flex-col">
        <ConteudoBarraLateral />
      </div>

      <div className="fixed left-3 top-2.5 z-50 md:hidden">
        <Botao
          variant="ghost"
          size="icon"
          onClick={() => definirMenuMovelAberto(true)}
          className="h-10 w-10 rounded-2xl border border-border bg-background/95 shadow-sm backdrop-blur-sm"
        >
          <Menu className="h-5 w-5" />
        </Botao>
      </div>

      {menuMovelAberto && (
        <>
          <div
            className="fixed inset-0 z-40 bg-black/50 md:hidden"
            onClick={() => definirMenuMovelAberto(false)}
          />
          <div className="fixed inset-y-0 left-0 z-50 w-64 md:hidden">
            <ConteudoBarraLateral
              aoFechar={() => definirMenuMovelAberto(false)}
            />
          </div>
        </>
      )}
    </>
  );
}
