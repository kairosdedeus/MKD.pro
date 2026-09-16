import { lazy } from "react";

export const PaginaLogin = lazy(() =>
  import("@/pages/LoginPage").then((modulo) => ({
    default: modulo.LoginPage,
  })),
);

export const PaginaTesteConexao = lazy(() =>
  import("@/pages/TestConnectionPage").then((modulo) => ({
    default: modulo.TestConnectionPage,
  })),
);

export const PainelGerencial = lazy(() =>
  import("@/pages/gerencial/GerencialDashboard").then((modulo) => ({
    default: modulo.GerencialDashboard,
  })),
);

export const PaginaEquipes = lazy(() =>
  import("@/pages/gerencial/TeamsPage").then((modulo) => ({
    default: modulo.TeamsPage,
  })),
);

export const PaginaUsuarios = lazy(() =>
  import("@/pages/gerencial/UsersPage").then((modulo) => ({
    default: modulo.UsersPage,
  })),
);

export const PaginaMusicas = lazy(() =>
  import("@/pages/songs/SongsPage").then((modulo) => ({
    default: modulo.SongsPage,
  })),
);

export const PainelLouvor = lazy(() =>
  import("@/pages/worship/WorshipDashboard").then((modulo) => ({
    default: modulo.WorshipDashboard,
  })),
);

export const PainelDanca = lazy(() =>
  import("@/pages/dance/DanceDashboard").then((modulo) => ({
    default: modulo.DanceDashboard,
  })),
);

export const PainelMidia = lazy(() =>
  import("@/pages/media/MediaDashboard").then((modulo) => ({
    default: modulo.MediaDashboard,
  })),
);

export const PainelObreiros = lazy(() =>
  import("@/pages/ushers/UshersDashboard").then((modulo) => ({
    default: modulo.UshersDashboard,
  })),
);

export const PainelCelulas = lazy(() =>
  import("@/pages/cells/CellsDashboard").then((modulo) => ({
    default: modulo.CellsDashboard,
  })),
);

export const PainelRedeCriancas = lazy(() =>
  import("@/pages/children/ChildrenNetworkDashboard").then((modulo) => ({
    default: modulo.ChildrenNetworkDashboard,
  })),
);

export const PaginaAudicoesLouvor = lazy(() =>
  import("@/pages/audicoes/AudicoesLouvorPage").then((modulo) => ({
    default: modulo.AudicoesLouvorPage,
  })),
);

export const PaginaGerencialAudicoes = lazy(() =>
  import("@/pages/gerencial/GerencialAudicoesPage").then((modulo) => ({
    default: modulo.GerencialAudicoesPage,
  })),
);

export const PaginaAcessoNegado = lazy(() =>
  import("@/pages/AccessDeniedPage").then((modulo) => ({
    default: modulo.AccessDeniedPage,
  })),
);
