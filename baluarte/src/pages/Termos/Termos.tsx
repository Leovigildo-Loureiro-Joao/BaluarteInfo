import { motion } from "framer-motion";
import { FiFileText, FiCheckCircle, FiAlertTriangle, FiMessageSquare } from "react-icons/fi";

const secoes = [
  {
    icone: FiFileText,
    titulo: "Utilização do portal",
    texto:
      "O portal da Igreja Baluarte destina-se a informar, partilhar conteúdos e facilitar a participação nas actividades da igreja. Ao utilizar este site, compromete-se a fazê-lo de forma respeitosa, lícita e em conformidade com estes termos.",
  },
  {
    icone: FiCheckCircle,
    titulo: "Conteúdos e propriedade",
    texto:
      "Os textos, imagens, vídeos e demais conteúdos publicados são propriedade da Igreja Baluarte ou utilizados com autorização. É permitida a partilha para fins pessoais e não comerciais, desde que citada a fonte. A reprodução comercial sem autorização prévia não é permitida.",
  },
  {
    icone: FiAlertTriangle,
    titulo: "Limitação de responsabilidade",
    texto:
      "Procuramos manter a informação do portal correta e atualizada, mas não garantimos que esteja isenta de erros ou omissões. A Igreja Baluarte não se responsabiliza por danos decorrentes da utilização do site ou de links externos disponibilizados para conveniência do utilizador.",
  },
  {
    icone: FiMessageSquare,
    titulo: "Alterações e contacto",
    texto:
      "Podemos atualizar estes termos sempre que necessário. A versão em vigor é a publicada nesta página. Em caso de dúvidas sobre estes termos, entre em contacto connosco através da página de Contacto.",
  },
];

export const TermosPage = () => {
  return (
    <div className="min-h-screen bg-gray-50 pt-24 pb-16">
      <section className="container-custom">
        <motion.div
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.5 }}
          className="max-w-4xl mx-auto"
        >
          <p className="text-primary-600 text-sm font-bold uppercase tracking-widest mb-3">
            Legal
          </p>
          <h1 className="text-4xl md:text-5xl font-bold text-gray-900 mb-4 font-heading">
            Termos de Uso
          </h1>
          <p className="text-gray-600 text-lg mb-10 leading-relaxed">
            Estes termos definem as regras de utilização do portal da Igreja Baluarte.
            Ao aceder e utilizar o site, concorda com as condições descritas abaixo.
          </p>

          <div className="space-y-6">
            {secoes.map((secao, index) => {
              const Icon = secao.icone;
              return (
                <motion.article
                  key={secao.titulo}
                  initial={{ opacity: 0, y: 16 }}
                  animate={{ opacity: 1, y: 0 }}
                  transition={{ duration: 0.4, delay: index * 0.08 }}
                  className="bg-white rounded-2xl border border-gray-100 shadow-sm p-6 md:p-8"
                >
                  <div className="flex items-start gap-4">
                    <div className="w-12 h-12 rounded-xl bg-primary-50 text-primary-600 flex items-center justify-center shrink-0">
                      <Icon size={22} />
                    </div>
                    <div>
                      <h2 className="text-xl font-semibold text-gray-900 mb-2">
                        {secao.titulo}
                      </h2>
                      <p className="text-gray-600 leading-relaxed">{secao.texto}</p>
                    </div>
                  </div>
                </motion.article>
              );
            })}
          </div>

          <p className="text-sm text-gray-500 mt-10">
            Última atualização: {new Date().toLocaleDateString("pt-PT")}
          </p>
        </motion.div>
      </section>
    </div>
  );
};
