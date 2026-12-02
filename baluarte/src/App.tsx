import { BrowserRouter as Router, Routes, Route } from 'react-router-dom'
import { MainLayout } from './layouts/mainLayout'
import AuthLayout from './layouts/authLayout'
import { Home } from './pages/Home'
import { PerfilPage } from './pages/Perfil/Perfil'
import { ActividadesPage } from './pages/Actividade/Actividade'
import { ActividadeDetalhe } from './pages/Actividade/ActividadeDetail'
import { MidiaPage } from './pages/Midia/Midia'
import { MidiaDetalhe } from './components/midia/MidiaDetail'
import { ArtigosPage } from './pages/Artigos/Artigos'
import { ArtigoDetalhe } from './pages/Artigos/ArtigosDetails'
import { ContactoPage } from './pages/Contacto'
import { SalvacaoPage } from './pages/Salvacao/Salvacao'
import { SalvacaoEditAdminPage } from './pages/Salvacao/SalvacaoEditAdmin'
import { PrivacidadePage } from './pages/Privacidade/Privacidade'
import { TermosPage } from './pages/Termos/Termos'
import Login from './pages/Auth/Login'
import Register from './pages/Auth/Register'
import { DashboardPage } from './pages/Admin/Dashboard'
import AdminLayout from './layouts/adminLayout'
import { ArtigosPageAdmin } from './pages/Artigos/ArtigosAdmin'
import { VideosPage } from './pages/Videos/Videos'
import { AudiosPage } from './pages/Audios/Audios'
import { GaleriaPage } from './pages/Galeria/Galeria'
import { ActividadesPageAdmin } from './pages/Actividade/ActividadeAdmin'
import { ActividadeDetails } from './pages/Actividade/ActividadeDetailAdmin'
import { MensagensPage } from './pages/Mensagem/MensagemAdmin'
import { UsuariosPage } from './pages/Usuarios/Usuarios'
import { ComentariosPage } from './pages/Comentarios/Comentarios'
import { InscricoesPage } from './pages/Inscricao/Inscricao'
import { ConfiguracoesPage } from './pages/Configuracoes/Configuracoes'
import { AjudaPage } from './pages/Admin/Ajuda'
import { AuditLogsPage } from './pages/Admin/AuditLogs'
import { NotificacoesPage } from './pages/Admin/Notificacoes'
import RequireAdmin from './components/auth/RequireAdmin'
import { SobrePage } from './pages/Sobre/Sobre'
import { ConteudoSobrePage } from './pages/Sobre/SobreEditAdmin'
import { PerfilAdminPage } from './pages/Perfil/PerfilAdmin'

function App() {
  return (
    <Router>
      <Routes>
        <Route path="/" element={<MainLayout />}>
          <Route index element={<Home />} />
          <Route path="home" element={<Home />} />
          <Route path="perfil/:userID" element={<PerfilPage />} />
          <Route path="actividades" element={<ActividadesPage />} />
          <Route path="sobre" element={<SobrePage />} />
          <Route path="actividades/:id" element={<ActividadeDetalhe />} />
          <Route path="midia" element={<MidiaPage />} />
          <Route path="midia/:id" element={<MidiaDetalhe />} />
          <Route path="artigos" element={<ArtigosPage />} />
          <Route path="artigos/:id" element={<ArtigoDetalhe />} />
          <Route path="salvacao" element={<SalvacaoPage />} />
          <Route path="contacto" element={<ContactoPage />} />
          <Route path="privacidade" element={<PrivacidadePage />} />
          <Route path="termos" element={<TermosPage />} />
          
        </Route>
        <Route path="/auth" element={<AuthLayout />}>
          <Route index element={<Login />} />
          <Route path="login" element={<Login />} />
          <Route path="register" element={<Register />} />
        </Route>
        <Route
          path="/admin"
          element={
            <RequireAdmin>
              <AdminLayout />
            </RequireAdmin>
          }
        >
          <Route index element={<DashboardPage />} />
          <Route path="dashboard" element={<DashboardPage />} />
          <Route path="artigos" element={<ArtigosPageAdmin />} />
          <Route path="videos" element={<VideosPage />} />
          <Route path="audios" element={<AudiosPage />} />
          <Route path="sobre" element={<ConteudoSobrePage />} />
          <Route path="salvacao" element={<SalvacaoEditAdminPage />} />
          <Route path="galeria" element={<GaleriaPage />} />
          <Route path="mensagens" element={<MensagensPage />} />
          <Route path="actividades" element={<ActividadesPageAdmin />} />
          <Route path="usuarios" element={<UsuariosPage />} />
          <Route path="comentarios" element={<ComentariosPage />} />
          <Route path="configuracoes" element={<ConfiguracoesPage />} />
          <Route path="ajuda" element={<AjudaPage />} />
          <Route path="audit" element={<AuditLogsPage />} />
          <Route path="notificacoes" element={<NotificacoesPage />} />
          <Route path="inscricoes" element={<InscricoesPage />} />
          <Route path="actividades/:id" element={<ActividadeDetails />} />
          <Route path="perfil/:userID" element={<PerfilPage />} />
          <Route path="profile" element={<PerfilAdminPage />} />
        </Route>
      </Routes>
    </Router>
  )
}

export default App
