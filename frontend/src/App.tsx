import { Navigate, Route, Routes } from 'react-router-dom';
import { AdminOnly, AppLayout } from './components/AppLayout';
import { Landing } from './pages/Landing';
import { Login, Register } from './pages/Auth';
import { OAuthCallback } from './pages/OAuthCallback';
import { Dashboard } from './pages/Dashboard';
import { Analyze } from './pages/Analyze';
import { AnalysisDetail } from './pages/AnalysisDetail';
import { HistoryPage } from './pages/History';
import { Chat } from './pages/Chat';
import { Forum } from './pages/Forum';
import { PostPage } from './pages/PostPage';
import { Products } from './pages/Products';
import { Profile } from './pages/Profile';
import { AdminPage } from './pages/admin/AdminPage';

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Landing />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/oauth2/callback" element={<OAuthCallback />} />

      <Route path="/app" element={<AppLayout />}>
        <Route index element={<Dashboard />} />
        <Route path="analyze" element={<Analyze />} />
        <Route path="analyses/:id" element={<AnalysisDetail />} />
        <Route path="history" element={<HistoryPage />} />
        <Route path="chat" element={<Chat />} />
        <Route path="chat/:id" element={<Chat />} />
        <Route path="forum" element={<Forum />} />
        <Route path="forum/:id" element={<PostPage />} />
        <Route path="products" element={<Products />} />
        <Route path="profile" element={<Profile />} />
        <Route
          path="admin"
          element={
            <AdminOnly>
              <AdminPage />
            </AdminOnly>
          }
        />
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
