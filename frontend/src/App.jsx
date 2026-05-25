import { Routes, Route } from 'react-router-dom';
import Navbar from './components/Navbar.jsx';
import ProtectedRoute from './components/ProtectedRoute.jsx';
import CatalogPage from './pages/CatalogPage.jsx';
import LoginPage from './pages/LoginPage.jsx';
import RegisterPage from './pages/RegisterPage.jsx';
import CarDetailsPage from './pages/CarDetailsPage.jsx';
import MyBookingsPage from './pages/MyBookingsPage.jsx';
import AccountPage from './pages/AccountPage.jsx';
import ManagerPage from './pages/ManagerPage.jsx';
import AnalyticsPage from './pages/AnalyticsPage.jsx';
import AdminCarsPage from './pages/AdminCarsPage.jsx';

export default function App() {
  return (
    <>
      <Navbar />
      <main className="page-wrapper">
        <Routes>
          <Route path="/" element={<CatalogPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/cars/:id" element={<CarDetailsPage />} />
          <Route
            path="/my-bookings"
            element={
              <ProtectedRoute>
                <MyBookingsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/account"
            element={
              <ProtectedRoute role="CLIENT">
                <AccountPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/manager"
            element={
              <ProtectedRoute roles={['MANAGER', 'ADMIN']}>
                <ManagerPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/analytics"
            element={
              <ProtectedRoute role="ADMIN">
                <AnalyticsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/cars"
            element={
              <ProtectedRoute role="ADMIN">
                <AdminCarsPage />
              </ProtectedRoute>
            }
          />
        </Routes>
      </main>
    </>
  );
}
