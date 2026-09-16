import { YoutubeMiniplayer as MiniplayerYoutube } from "@/components/shared/YoutubeMiniplayer";
import { useYoutubeMiniplayerStore as usarArmazenamentoMiniplayerYoutube } from "@/stores/youtubeMiniplayerStore";

export function MiniplayerYoutubeGlobal() {
  const { url: enderecoVideo, title: titulo, close: fechar } =
    usarArmazenamentoMiniplayerYoutube();

  if (!enderecoVideo) return null;

  return <MiniplayerYoutube url={enderecoVideo} title={titulo} onClose={fechar} />;
}
