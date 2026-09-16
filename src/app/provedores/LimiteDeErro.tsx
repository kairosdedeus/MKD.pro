import { Component, type ErrorInfo, type ReactNode } from "react";

interface PropriedadesLimiteDeErro {
  children: ReactNode;
}

interface EstadoLimiteDeErro {
  ocorreuErro: boolean;
}

export class LimiteDeErro extends Component<
  PropriedadesLimiteDeErro,
  EstadoLimiteDeErro
> {
  public state: EstadoLimiteDeErro = { ocorreuErro: false };

  public static getDerivedStateFromError(): EstadoLimiteDeErro {
    return { ocorreuErro: true };
  }

  public componentDidCatch(erro: Error, informacoes: ErrorInfo) {
    // Não inclua dados de sessão ou dados pessoais em registros de erro.
    console.error("Erro não tratado na interface", {
      mensagem: erro.message,
      pilhaComponente: informacoes.componentStack,
    });
  }

  public render() {
    if (this.state.ocorreuErro) {
      return (
        <main className="flex min-h-screen items-center justify-center bg-background px-6 text-foreground">
          <section className="w-full max-w-md rounded-lg border border-border bg-card p-6 text-center shadow-sm">
            <h1 className="text-xl font-semibold">Não foi possível carregar esta tela</h1>
            <p className="mt-2 text-sm text-muted-foreground">
              Atualize a página. Se o problema continuar, informe a liderança do sistema.
            </p>
          </section>
        </main>
      );
    }

    return this.props.children;
  }
}
