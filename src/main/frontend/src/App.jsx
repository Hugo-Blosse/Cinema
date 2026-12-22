import { useState, useEffect } from 'react';
import './App.css';
import Repertoire from './components/Repertoire';
import SeatPicker from './components/SeatPicker';
import Login from './components/Login';
import Register from './components/Register';
import MyBookings from './components/MyBookings';
import AdminPanel from './components/AdminPanel';
import { authService } from './services/api';

function App() {
  const [user, setUser] = useState(null);
  const [view, setView] = useState('repertoire'); // 'repertoire', 'login', 'register', 'seatpicker', 'mybookings', 'admin'
  const [selectedScreening, setSelectedScreening] = useState(null);

  useEffect(() => {
    const token = localStorage.getItem('token');
    const userId = localStorage.getItem('userId');
    const role = localStorage.getItem('role');
    if (token && userId) {
      setUser({ userId, role });
    }
  }, []);

  const handleLoginSuccess = (userData) => {
    setUser(userData);
    setView('repertoire');
  };

  const handleLogout = () => {
    authService.logout();
    setUser(null);
    setView('repertoire');
    setSelectedScreening(null);
  };

  const selectScreening = (screening) => {
    setSelectedScreening(screening);
    setView('seatpicker');
  };

  return (
    <div className="App">
      <header className="navbar">
        <h1 onClick={() => setView('repertoire')}>Kino</h1>
        <div className="nav-links">
          <button onClick={() => setView('repertoire')}>Repertoire</button>
          {user ? (
            <>
              <button onClick={() => setView('mybookings')}>My Bookings</button>
              {user.role === 'ADMIN' && (
                <button onClick={() => setView('admin')} className="admin-link">Admin Panel</button>
              )}
              <span className="user-info">User: {user.role}</span>
              <button onClick={handleLogout} className="logout-btn">Logout</button>
            </>
          ) : (
            <>
              <button onClick={() => setView('login')}>Login</button>
              <button onClick={() => setView('register')}>Register</button>
            </>
          )}
        </div>
      </header>

      <main>
        {view === 'repertoire' && (
          <>
            <div className="hero-banner">
              <div className="hero-overlay"></div>
              <div className="hero-content">
                <span className="hero-tag">Now Showing</span>
                <h2 className="hero-title">Experience the Magic of Cinema</h2>
                <p className="hero-subtitle">Book tickets for the latest blockbusters, select premium seats, and enjoy unmatched sound and picture quality.</p>
              </div>
            </div>
            <Repertoire onSelectScreening={selectScreening} />
          </>
        )}

        {view === 'login' && (
          <Login 
            onLoginSuccess={handleLoginSuccess} 
            onSwitchToRegister={() => setView('register')} 
          />
        )}

        {view === 'register' && (
          <Register 
            onRegisterSuccess={handleLoginSuccess} 
            onSwitchToLogin={() => setView('login')} 
          />
        )}

        {view === 'seatpicker' && selectedScreening && (
          <SeatPicker 
            screening={selectedScreening} 
            userId={user?.userId} 
            onBack={() => setView('repertoire')} 
          />
        )}

        {view === 'mybookings' && user && (
          <MyBookings userId={user.userId} />
        )}

        {view === 'admin' && user?.role === 'ADMIN' && (
          <AdminPanel />
        )}
      </main>

      <footer className="footer">
        <div className="footer-content">
          <div className="footer-logo">Kino</div>
          <p className="footer-text">Premium Cinema Reservation System &copy; {new Date().getFullYear()}. All rights reserved.</p>
          <div className="footer-links">
            <span>About Us</span>
            <span>Terms of Service</span>
            <span>Privacy Policy</span>
            <span>Contact</span>
          </div>
        </div>
      </footer>
    </div>
  );
}

export default App;
