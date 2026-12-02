import { useEffect, useState } from "react";
import { FaWhatsapp } from "react-icons/fa";
import { apiFetch } from "../../utils/api";
import type { PublicContactConfigDto } from "../../types/api";

const toWhatsHref = (raw: string, message?: string) => {
  const digits = (raw ?? "").replace(/[^\d]/g, "");
  if (!digits) return null;
  const base = `https://wa.me/${digits}`;
  if (!message) return base;
  return `${base}?text=${encodeURIComponent(message)}`;
};

export const WhatsAppButton = () => {
  const [whatsapp, setWhatsapp] = useState<string>("");

  useEffect(() => {
    let active = true;
    const controller = new AbortController();
    (async () => {
      try {
        const res = await apiFetch("/public/contacto-config", { signal: controller.signal });
        if (!res.ok) return;
        const payload = (await res.json()) as PublicContactConfigDto;
        if (active && payload.whatsapp) setWhatsapp(payload.whatsapp);
      } catch {
        // fallback silencioso: usa o número default no href só se configurado
      }
    })();
    return () => {
      active = false;
      controller.abort();
    };
  }, []);

  const href = toWhatsHref(whatsapp, "Olá! Gostaria de entrar em contacto com a Igreja Baluarte.");
  if (!href) return null;

  return (
    <a
      href={href}
      target="_blank"
      rel="noopener noreferrer"
      aria-label="Falar no WhatsApp"
      title="Falar no WhatsApp"
      className="fixed bottom-6 right-6 z-50 flex h-14 w-14 items-center justify-center rounded-full bg-[#25D366] text-white shadow-lg shadow-black/20 transition-transform hover:scale-105 hover:bg-[#1ebe5d] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#25D366]"
    >
      <FaWhatsapp size={30} />
    </a>
  );
};
