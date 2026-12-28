import { Wrench } from "lucide-react";
import { Link } from "react-router-dom";

import { Button } from "@/components/ui/button";

export function MaintenancePage() {
  return (
    <div className="flex min-h-[60vh] items-center justify-center p-4">
      <section className="w-full max-w-xl rounded-2xl border border-border bg-card p-8 text-center shadow-sm">
        <div className="mx-auto flex h-16 w-16 items-center justify-center rounded-full bg-primary/10 text-primary">
          <Wrench className="h-8 w-8" />
        </div>
        <p className="mt-6 text-sm font-semibold uppercase tracking-widest text-primary">
          Manutenção temporária
        </p>
        <h1 className="mt-3 text-2xl font-bold text-foreground">
          Validações de usuários em configuração
        </h1>
        <p className="mt-3 text-sm leading-6 text-muted-foreground">
          O gerenciamento de usuários está temporariamente indisponível enquanto
          configuramos as validações de segurança. Tente novamente mais tarde.
        </p>
        <Button asChild className="mt-6">
          <Link to="/app">Voltar ao início</Link>
        </Button>
      </section>
    </div>
  );
}
