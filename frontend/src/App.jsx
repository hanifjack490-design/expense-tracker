import { useState, lazy, Suspense } from "react";
import Login from "./pages/Login";

// Load these pages only when needed.
const Register = lazy(() => import("./pages/Register"));
const Dashboard = lazy(() => import("./pages/Dashboard"));

function App() {
  const [session, setSession] = useState(null);
  const [showRegister, setShowRegister] = useState(false);

  return (
    <Suspense
      fallback={
        <main className="login-container">
          <p role="status" style={{ color: "white" }}>
            Loading...
          </p>
        </main>
      }
    >
      {session ? (
        <Dashboard session={session} onLogout={() => setSession(null)} />
      ) : showRegister ? (
        <Register onSwitchToLogin={() => setShowRegister(false)} />
      ) : (
        <Login
          onLogin={setSession}
          onSwitchToRegister={() => setShowRegister(true)}
        />
      )}
    </Suspense>
  );
}

export default App;
