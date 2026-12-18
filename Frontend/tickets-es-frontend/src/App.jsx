import { useState } from 'react';
import { BrowserRouter, Routes, Route, Navigate, Outlet } from 'react-router-dom';
import { AuthProvider, useAuth } from './auth/AuthContext';
import MainLayout from './components/Layout/MainLayout';
import ErrorBoundary from './components/ui/ErrorBoundary';
import LoginPage from './features/auth/LoginPage';
import DashboardPage from './features/dashboard/DashboardPage';
import TicketFormModal from './features/tickets/TicketFormModal';
import TicketDetailPage from './features/tickets/TicketDetailPage';
import AreasPage from './features/areas/AreasPage';
import UsersPage from './features/usuarios/UsersPage';
import AuditPage from './features/auditorias/AuditPage';

function PrivateOutlet() {
  const { isAuthenticated } = useAuth();
  const [openModal, setOpenModal] = useState(false);
  const [refreshKey, setRefreshKey] = useState(0);

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />;
  }

  return (
    <MainLayout onOpenCreateModal={() => setOpenModal(true)}>
      <ErrorBoundary>
        <Outlet context={{ refreshKey, openCreateModal: () => setOpenModal(true) }} />
      </ErrorBoundary>

      <TicketFormModal
        isOpen={openModal}
        onClose={() => setOpenModal(false)}
        onCreated={() => setRefreshKey((prev) => prev + 1)}
      />
    </MainLayout>
  );
}

function AdminOutlet() {
  const { isAdmin } = useAuth();
  if (!isAdmin) {
    return (
      <div className="max-w-lg mx-auto mt-10 bg-white border border-rose-200 rounded-xl p-6 text-center">
        <h2 className="text-base font-bold text-rose-800">Acceso denegado (403)</h2>
        <p className="text-sm text-slate-600 mt-1">
          Esta sección es exclusiva para usuarios con rol ADMIN.
        </p>
      </div>
    );
  }
  return <Outlet />;
}

export default function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<LoginPage />} />

          <Route element={<PrivateOutlet />}>
            <Route path="/dashboard" element={<DashboardPage />} />
            <Route path="/tickets" element={<DashboardPage />} />

            <Route path="/admin" element={<AdminOutlet />}>
              
              <Route path="usuarios" element={<UsersPage />} />

              <Route path="areas" element={<AreasPage />} />
              
              <Route path="auditoria" element={<AuditPage/>}/>
            </Route>

              <Route path="/tickets/:id" element={<TicketDetailPage />} />  
          </Route>

          <Route path="*" element={<Navigate to="/dashboard" replace />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  );
}