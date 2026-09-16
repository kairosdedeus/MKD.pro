import { createClient } from "@supabase/supabase-js";

const urlSupabase = import.meta.env.VITE_SUPABASE_URL;
const chavePublicaSupabase =
  import.meta.env.VITE_SUPABASE_PUBLISHABLE_KEY ??
  import.meta.env.VITE_SUPABASE_ANON_KEY;

if (!urlSupabase || !chavePublicaSupabase) {
  throw new Error("Variáveis públicas do Supabase não configuradas");
}

/**
 * Cliente para código de infraestrutura. A chave usada aqui é pública por design;
 * a autorização real é feita por Auth, grants e RLS no Supabase.
 */
export const clienteSupabase = createClient(urlSupabase, chavePublicaSupabase, {
  auth: {
    persistSession: true,
    autoRefreshToken: true,
  },
});
