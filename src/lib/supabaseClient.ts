// Compatibilidade temporária para os módulos legados.
// Novos módulos devem importar `clienteSupabase` de `@/infraestrutura/supabase`.
export { clienteSupabase as supabase } from "@/infraestrutura/supabase/clienteSupabase";
