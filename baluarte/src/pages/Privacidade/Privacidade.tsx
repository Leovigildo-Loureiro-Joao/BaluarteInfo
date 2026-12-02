import { motion } from "framer-motion";
import { FiShield, FiDatabase, FiLock, FiMail } from "react-icons/fi";

const secoes = [
  {
    icone: FiDatabase,
    titulo: "Dados que recolhemos",
    texto:
      "Recolhemos apenas os dados necessários para o funcionamento do portal: nome, email, telefone e informações fornecidas em formulários como inscrições, contacto e newsletter. Dados de navegação (como páginas visitadas) podem ser recolhidos de forma agregada para melhorar a experiência.",
  },
  {
    icone: FiLock,
    titulo: "Como utilizamos os seus dados",
    texto:
      "Os dados são utilizados para gerir inscrições em actividades, enviar comunicações solicitadas (como confirmações e notificações), responder a mensagens de contacto e melhorar os nossos serviços. Não vendemos nem partilhamos os seus dados pessoais com terceiros para fins comerciais.",
  },
  {
    icone: FiShield,
    titulo: "Proteção e conservação",
    texto:
      "Aplicamos medidas técnicas e organizacionais adequadas para proteger os seus dados contra acesso não autorizado, perda ou alteração. Conservamos os dados apenas pelo tempo necessário às finalidades para as quais foram recolhidos ou conforme exigido por lei.",
  },
  {
    icone: FiMail,
    titulo: "Os seus direitos e contacto",
    texto:
      "Pode solicitar acesso, correção ou eliminação dos seus dados pessoais a qualquer momento. Para exercer estes direitos ou esclarecer dúvidas sobre esta política, contacte-nos através da página de Contacto ou pelo email indicado no rodapé do site.",
  },
];

export const PrivacidadePage = () => {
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
            Política de Privacidade
          </h1>
          <p className="text-gray-600 text-lg mb-10 leading-relaxed">
            A Igreja Baluarte respeita a sua privacidade e compromete-se a proteger os
            seus dados pessoais. Esta política explica que informações recolhemos, como
            as utilizamos e quais são os seus direitos.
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
