import { Toaster as Notificador } from "@/components/ui/toaster";
import { MiniplayerYoutubeGlobal } from "@/app/componentes/MiniplayerYoutubeGlobal";
import { CarregadorRotas } from "@/app/rotas/guardasDeRota";
import { RotasAutenticadas } from "@/app/rotas/RotasAutenticadas";
import { RotasPublicas } from "@/app/rotas/RotasPublicas";
import { useAuthStore as usarArmazenamentoAutenticacao } from "@/stores/authStore";

export default function Aplicacao() {
  const { user: usuario, loading: carregando } = usarArmazenamentoAutenticacao();

  if (carregando) return <CarregadorRotas />;

  return (
    <>
      {usuario ? <RotasAutenticadas /> : <RotasPublicas />}
      <MiniplayerYoutubeGlobal />
      <Notificador />
    </>
  );
}
