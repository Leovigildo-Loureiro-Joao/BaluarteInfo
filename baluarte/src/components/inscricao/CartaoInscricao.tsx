import { forwardRef, useEffect, useImperativeHandle, useRef, useState } from "react";
import QRCode from "qrcode";
import { FiCalendar, FiClock, FiHash, FiMail, FiMapPin, FiPhone, FiUser } from "react-icons/fi";
import { icone } from "../../assets/Assets";

export interface CartaoInscricaoProps {
  inscricaoId?: number | null;
  titulo: string;
  tema?: string;
  dataEvento: string;
  endereco?: string;
  organizador?: string;
  nome: string;
  email: string;
  telefone?: string;
  status?: string;
  /** QR já gerado pelo backend (blob URL ou data URL). */
  qrDataUrl?: string;
  /** Payload do QR quando o QR é gerado no cliente. */
  qrPayload?: string;
  fileName?: string;
}

export interface CartaoInscricaoHandle {
  download: () => void;
}

const formatDataEvento = (raw: string) => {
  if (!raw) return "-";
  const date = new Date(raw);
  if (Number.isNaN(date.getTime())) return raw;
  return date.toLocaleString("pt-BR", {
    day: "2-digit",
    month: "long",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
};

const safe = (value?: string | number | null) => {
  const text = value == null ? "" : String(value);
  return text.trim() || "-";
};

const imageCache = new Map<string, Promise<HTMLImageElement>>();

const loadImage = (src: string): Promise<HTMLImageElement> => {
  if (!src) return Promise.reject(new Error("Sem imagem"));
  let cached = imageCache.get(src);
  if (!cached) {
    cached = new Promise<HTMLImageElement>((resolve, reject) => {
      const image = new Image();
      image.onload = () => resolve(image);
      image.onerror = reject;
      image.src = src;
    });
    imageCache.set(src, cached);
  }
  return cached;
};

let logoBrancoCache: Promise<HTMLCanvasElement> | null = null;

/** O logótipo é escuro; inverte os píxeis para o usar sobre o cabeçalho preto. */
const loadLogoBranco = (): Promise<HTMLCanvasElement> => {
  if (!logoBrancoCache) {
    logoBrancoCache = loadImage(icone).then((image) => {
      const canvas = document.createElement("canvas");
      canvas.width = image.naturalWidth || 256;
      canvas.height = image.naturalHeight || 256;
      const ctx = canvas.getContext("2d");
      if (!ctx) return canvas;
      ctx.drawImage(image, 0, 0, canvas.width, canvas.height);
      const pixels = ctx.getImageData(0, 0, canvas.width, canvas.height);
      for (let i = 0; i < pixels.data.length; i += 4) {
        if (pixels.data[i + 3] === 0) continue;
        pixels.data[i] = 255 - pixels.data[i];
        pixels.data[i + 1] = 255 - pixels.data[i + 1];
        pixels.data[i + 2] = 255 - pixels.data[i + 2];
      }
      ctx.putImageData(pixels, 0, 0);
      return canvas;
    });
  }
  return logoBrancoCache;
};

const roundRect = (ctx: CanvasRenderingContext2D, x: number, y: number, w: number, h: number, r: number) => {
  const radius = Math.min(r, w / 2, h / 2);
  ctx.beginPath();
  ctx.moveTo(x + radius, y);
  ctx.arcTo(x + w, y, x + w, y + h, radius);
  ctx.arcTo(x + w, y + h, x, y + h, radius);
  ctx.arcTo(x, y + h, x, y, radius);
  ctx.arcTo(x, y, x + w, y, radius);
  ctx.closePath();
};

const wrapText = (
  ctx: CanvasRenderingContext2D,
  text: string,
  x: number,
  y: number,
  maxWidth: number,
  lineHeight: number,
  maxLines = 2,
) => {
  const words = text.split(/\s+/).filter(Boolean);
  let line = "";
  let lines = 0;
  for (const word of words) {
    const candidate = line ? `${line} ${word}` : word;
    if (ctx.measureText(candidate).width <= maxWidth || !line) {
      line = candidate;
      continue;
    }
    ctx.fillText(line, x, y);
    y += lineHeight;
    lines += 1;
    if (lines >= maxLines) return y;
    line = word;
  }
  if (line && lines < maxLines) {
    ctx.fillText(line, x, y);
    y += lineHeight;
  }
  return y;
};

const Campo = ({
  icon,
  label,
  value,
}: {
  icon: React.ReactNode;
  label: string;
  value: string;
}) => (
  <div className="flex items-start gap-2.5">
    <span className="mt-0.5 text-primary-500">{icon}</span>
    <div className="min-w-0">
      <p className="text-[10px] font-semibold uppercase tracking-wider text-gray-400">{label}</p>
      <p className="truncate text-sm text-gray-700">{value}</p>
    </div>
  </div>
);

export const CartaoInscricao = forwardRef<CartaoInscricaoHandle, CartaoInscricaoProps>(
  (
    {
      inscricaoId,
      titulo,
      tema,
      dataEvento,
      endereco,
      organizador,
      nome,
      email,
      telefone,
      status,
      qrDataUrl,
      qrPayload,
      fileName,
    },
    ref,
  ) => {
    const [qrCliente, setQrCliente] = useState("");
    const qrSrc = qrDataUrl || qrCliente;

    useEffect(() => {
      if (!qrPayload || qrDataUrl) return;
      let ativo = true;
      QRCode.toDataURL(qrPayload, { width: 640, margin: 2, errorCorrectionLevel: "M" })
        .then((url: string) => {
          if (ativo) setQrCliente(url);
        })
        .catch(() => {
          if (ativo) setQrCliente("");
        });
      return () => {
        ativo = false;
      };
    }, [qrPayload, qrDataUrl]);

    const gerarPng = async (): Promise<string> => {
      const largura = 900;
      const altura = 1180;
      const canvas = document.createElement("canvas");
      canvas.width = largura;
      canvas.height = altura;
      const ctx = canvas.getContext("2d");
      if (!ctx) return "";

      ctx.fillStyle = "#ffffff";
      ctx.fillRect(0, 0, largura, altura);

      // Cabeçalho da marca
      ctx.fillStyle = "#171717";
      ctx.fillRect(0, 0, largura, 150);
      try {
        const logo = await loadLogoBranco();
        ctx.drawImage(logo, 52, 37, 76, 76);
      } catch {
        // Segue sem logótipo se o asset não estiver disponível.
      }
      ctx.fillStyle = "#ffffff";
      ctx.font = "bold 30px Georgia, 'Times New Roman', serif";
      ctx.fillText("IGREJA BALUARTE", 150, 70);
      ctx.fillStyle = "#a3a3a3";
      ctx.font = "16px Arial, Helvetica, sans-serif";
      ctx.fillText("Uma comunidade de fé, comunhão e serviço", 150, 100);
      ctx.fillStyle = "#CB2020";
      ctx.fillRect(52, 138, 52, 4);

      // Actividade
      ctx.fillStyle = "#CB2020";
      ctx.font = "bold 14px Arial, Helvetica, sans-serif";
      ctx.fillText("CARTÃO DE INSCRIÇÃO", 56, 205);

      ctx.fillStyle = "#171717";
      ctx.font = "bold 34px Georgia, 'Times New Roman', serif";
      let y = wrapText(ctx, safe(titulo), 56, 250, 780, 44, 2);

      if (tema?.trim()) {
        ctx.fillStyle = "#6b7280";
        ctx.font = "italic 18px Arial, Helvetica, sans-serif";
        y = wrapText(ctx, tema, 56, y + 10, 780, 24, 1);
      }

      // Painel de dados da actividade
      const painelY = Math.max(340, y + 24);
      ctx.fillStyle = "#f9fafb";
      roundRect(ctx, 56, painelY, 788, 160, 18);
      ctx.fill();

      const linhas: Array<[string, string]> = [
        ["Data e hora", formatDataEvento(dataEvento)],
        ["Local", safe(endereco)],
        ["Moderador", safe(organizador)],
      ];
      linhas.forEach(([label, value], index) => {
        const linhaY = painelY + 40 + index * 45;
        ctx.fillStyle = "#9ca3af";
        ctx.font = "bold 13px Arial, Helvetica, sans-serif";
        ctx.fillText(label.toUpperCase(), 80, linhaY);
        ctx.fillStyle = "#1f2937";
        ctx.font = "18px Arial, Helvetica, sans-serif";
        ctx.fillText(value.slice(0, 72), 80, linhaY + 22);
      });

      // Inscrito
      const inscritoY = painelY + 196;
      ctx.strokeStyle = "#e5e7eb";
      ctx.setLineDash([6, 6]);
      ctx.beginPath();
      ctx.moveTo(56, inscritoY - 24);
      ctx.lineTo(844, inscritoY - 24);
      ctx.stroke();
      ctx.setLineDash([]);

      ctx.fillStyle = "#CB2020";
      ctx.font = "bold 13px Arial, Helvetica, sans-serif";
      ctx.fillText("INSCRITO", 56, inscritoY + 6);
      ctx.fillStyle = "#171717";
      ctx.font = "bold 26px Georgia, 'Times New Roman', serif";
      ctx.fillText(safe(nome).slice(0, 40), 56, inscritoY + 44);
      ctx.fillStyle = "#4b5563";
      ctx.font = "17px Arial, Helvetica, sans-serif";
      ctx.fillText(safe(email).slice(0, 52), 56, inscritoY + 78);
      ctx.fillText(safe(telefone).slice(0, 30), 56, inscritoY + 106);

      if (inscricaoId != null) {
        ctx.fillStyle = "#171717";
        roundRect(ctx, 680, inscritoY - 8, 164, 68, 12);
        ctx.fill();
        ctx.fillStyle = "#a3a3a3";
        ctx.font = "11px Arial, Helvetica, sans-serif";
        ctx.fillText("N.º DE INSCRIÇÃO", 700, inscritoY + 16);
        ctx.fillStyle = "#ffffff";
        ctx.font = "bold 24px Arial, Helvetica, sans-serif";
        ctx.fillText(String(inscricaoId), 700, inscritoY + 46);
      }

      // QR
      const qrY = Math.max(inscritoY + 140, 720);
      ctx.fillStyle = "#ffffff";
      roundRect(ctx, 56, qrY, 788, 340, 18);
      ctx.fill();
      ctx.strokeStyle = "#f3f4f6";
      ctx.lineWidth = 2;
      ctx.stroke();

      if (qrSrc) {
        try {
          const qrImage = await loadImage(qrSrc);
          const tamanho = 270;
          const qrX = (largura - tamanho) / 2;
          ctx.fillStyle = "#ffffff";
          ctx.fillRect(qrX - 14, qrY + 18, tamanho + 28, tamanho + 28);
          ctx.drawImage(qrImage, qrX, qrY + 32, tamanho, tamanho);
        } catch {
          ctx.fillStyle = "#6b7280";
          ctx.font = "16px Arial, Helvetica, sans-serif";
          ctx.fillText("QR indisponível", 390, qrY + 170);
        }
      } else {
        ctx.fillStyle = "#9ca3af";
        ctx.font = "16px Arial, Helvetica, sans-serif";
        ctx.fillText("A gerar QR...", 400, qrY + 170);
      }

      ctx.textAlign = "center";
      ctx.fillStyle = "#6b7280";
      ctx.font = "15px Arial, Helvetica, sans-serif";
      ctx.fillText("Apresente este código no check-in", largura / 2, qrY + 322);
      ctx.textAlign = "left";

      // Rodapé
      ctx.fillStyle = "#e5e7eb";
      ctx.fillRect(56, 1120, 788, 1);
      ctx.fillStyle = "#9ca3af";
      ctx.font = "13px Arial, Helvetica, sans-serif";
      ctx.fillText("Igreja Baluarte · Cartão de inscrição", 56, 1152);
      ctx.textAlign = "right";
      ctx.fillText(`Emitido em ${new Date().toLocaleDateString("pt-BR")}`, 844, 1152);
      ctx.textAlign = "left";

      return canvas.toDataURL("image/png");
    };

    useImperativeHandle(ref, () => ({
      download: () => {
        void gerarPng().then((dataUrl) => {
          if (!dataUrl) return;
          const link = document.createElement("a");
          link.href = dataUrl;
          link.download = fileName || `cartao-inscricao-${inscricaoId ?? "actividade"}.png`;
          document.body.appendChild(link);
          link.click();
          link.remove();
        });
      },
    }));

    return (
      <div className="cartao-inscricao relative overflow-hidden rounded-3xl border border-gray-200 bg-white shadow-xl print:rounded-none print:border-0 print:shadow-none">
        <div className="flex items-center gap-4 bg-gray-900 px-6 py-5 sm:px-8">
          <img
            src={icone}
            alt="Logótipo da Igreja Baluarte"
            className="h-12 w-12 shrink-0 object-contain invert"
          />
          <div className="min-w-0">
            <p className="text-[10px] uppercase tracking-[0.3em] text-gray-400">Igreja</p>
            <p className="font-serif text-2xl leading-tight tracking-[0.12em] text-white">Baluarte</p>
          </div>
          <div className="ml-auto text-right">
            {status && (
              <span className="inline-block rounded-full bg-white/10 px-3 py-1 text-[11px] font-semibold text-white">
                {status}
              </span>
            )}
            <div className="ml-auto mt-2 h-[2px] w-10 bg-[#CB2020]" />
          </div>
        </div>

        <div className="px-6 py-6 sm:px-8">
          <p className="text-[10px] font-bold uppercase tracking-[0.25em] text-[#CB2020]">
            Cartão de inscrição
          </p>
          <h4 className="mt-2 font-serif text-2xl leading-snug text-gray-900">{safe(titulo)}</h4>
          {tema?.trim() && <p className="mt-1 text-sm italic text-gray-500">{tema}</p>}

          <div className="mt-5 grid gap-x-6 gap-y-3 rounded-2xl bg-gray-50 p-4 sm:grid-cols-2">
            <Campo icon={<FiCalendar size={15} />} label="Data e hora" value={formatDataEvento(dataEvento)} />
            <Campo icon={<FiClock size={15} />} label="Moderador" value={safe(organizador)} />
            <Campo icon={<FiMapPin size={15} />} label="Local" value={safe(endereco)} />
            <Campo icon={<FiHash size={15} />} label="N.º de inscrição" value={inscricaoId == null ? "-" : String(inscricaoId)} />
          </div>

          <div className="my-6 border-t border-dashed border-gray-200" />

          <div className="flex items-start justify-between gap-4">
            <div className="min-w-0">
              <p className="text-[10px] font-bold uppercase tracking-[0.25em] text-[#CB2020]">Inscrito</p>
              <p className="mt-2 flex items-center gap-2 font-semibold text-gray-900">
                <FiUser size={16} className="shrink-0 text-primary-500" />
                <span className="truncate">{safe(nome)}</span>
              </p>
              <p className="mt-1.5 flex items-center gap-2 text-sm text-gray-600">
                <FiMail size={14} className="shrink-0 text-primary-500" />
                <span className="truncate">{safe(email)}</span>
              </p>
              {telefone && (
                <p className="mt-1.5 flex items-center gap-2 text-sm text-gray-600">
                  <FiPhone size={14} className="shrink-0 text-primary-500" />
                  <span className="truncate">{safe(telefone)}</span>
                </p>
              )}
            </div>
          </div>

          <div className="mt-6 flex flex-col items-center rounded-2xl border border-gray-100 bg-white p-5">
            {qrSrc ? (
              <img
                src={qrSrc}
                alt={`QR Code da inscrição${inscricaoId != null ? ` n.º ${inscricaoId}` : ""}`}
                className="h-44 w-44 object-contain"
              />
            ) : (
              <div className="flex h-44 w-44 items-center justify-center rounded-lg bg-gray-50 text-center text-xs text-gray-400">
                A gerar QR...
              </div>
            )}
            <p className="mt-3 text-center text-xs text-gray-500">
              Apresente este código no check-in
            </p>
          </div>

          <p className="mt-5 text-center text-[11px] text-gray-400">
            Igreja Baluarte · Uma comunidade de fé, comunhão e serviço
          </p>
        </div>
      </div>
    );
  },
);

CartaoInscricao.displayName = "CartaoInscricao";
