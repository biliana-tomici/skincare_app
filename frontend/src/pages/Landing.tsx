import { Link, Navigate } from 'react-router-dom';
import { ArrowRight, Camera, Check, MessageCircleHeart, ShieldCheck, Sparkles, UsersRound } from 'lucide-react';
import { useAuth } from '../auth/AuthContext';
import { Brand } from '../components/ui';

const features = [
  {
    icon: Camera,
    tint: ['var(--rose-50)', 'var(--rose)'],
    title: 'Analiză din fotografie',
    text: 'Încarci un selfie, iar modelul nostru identifică tipul de piele și semne de acnee, roșeață, pete sau riduri.',
  },
  {
    icon: Sparkles,
    tint: ['var(--gold-50)', 'var(--gold)'],
    title: 'Rutină personalizată',
    text: 'Primești pași concreți și produse potrivite profilului tău, nu sfaturi generice.',
  },
  {
    icon: MessageCircleHeart,
    tint: ['var(--sage-50)', 'var(--sage)'],
    title: 'Asistent disponibil oricând',
    text: 'Întreabă orice despre ingrediente, ordinea produselor sau rutina de seară și primești răspuns imediat.',
  },
  {
    icon: UsersRound,
    tint: ['var(--rose-50)', 'var(--rose-600)'],
    title: 'O comunitate caldă',
    text: 'Împărtășește-ți rutina, descoperă recomandările altora și află ce a funcționat pentru ei.',
  },
];

export function Landing() {
  const { user } = useAuth();
  if (user) return <Navigate to="/app" replace />;

  return (
    <div className="landing">
      <header className="landing-nav">
        <Brand to="/" />
        <div className="row">
          <Link to="/login" className="btn btn-ghost">
            Autentificare
          </Link>
          <Link to="/register" className="btn btn-primary">
            Începe gratuit
          </Link>
        </div>
      </header>

      <section className="hero">
        <div className="blob" style={{ width: 420, height: 420, background: '#f2cfc3', top: -80, right: 80 }} />
        <div className="blob" style={{ width: 320, height: 320, background: '#dfe8db', bottom: 0, left: -60 }} />

        <div className="fade-up">
          <span className="eyebrow">Îngrijire inteligentă a pielii</span>
          <h1 style={{ marginTop: 18 }}>
            Pielea ta, <em>înțeleasă</em> în câteva secunde.
          </h1>
          <p className="hero-lead">
            Lumière folosește inteligența artificială pentru a-ți analiza tenul dintr-o simplă fotografie și îți
            construiește o rutină pe măsură.
          </p>
          <div className="row wrap">
            <Link to="/register" className="btn btn-rose btn-lg">
              Analizează-ți pielea <ArrowRight />
            </Link>
            <Link to="/login" className="btn btn-outline btn-lg">
              Am deja cont
            </Link>
          </div>
          <div className="row wrap small muted" style={{ marginTop: 28, gap: 20 }}>
            {['Rezultat în sub un minut', 'Fotografii private', 'Fără card bancar'].map((t) => (
              <span key={t} className="row" style={{ gap: 6 }}>
                <Check size={16} color="var(--sage)" /> {t}
              </span>
            ))}
          </div>
        </div>

        <div className="hero-visual">
          <div className="hero-photo">
            <div className="scan-line" />
          </div>
          <div className="float-card" style={{ top: 40, right: 0, width: 210, animationDelay: '.2s' }}>
            <div className="tiny muted">Tip de piele</div>
            <div className="serif" style={{ fontSize: '1.4rem', marginTop: 2 }}>
              Mixtă
            </div>
            <div className="bar" style={{ marginTop: 10 }}>
              <span style={{ width: '87%', background: 'linear-gradient(90deg,#e5aa9b,#a8604f)' }} />
            </div>
            <div className="tiny muted" style={{ marginTop: 6 }}>
              87% încredere
            </div>
          </div>
          <div className="float-card" style={{ bottom: 0, left: -20, width: 240, animationDelay: '.4s' }}>
            <div className="row" style={{ gap: 10 }}>
              <span className="feature-icon" style={{ margin: 0, width: 36, height: 36, background: 'var(--sage-50)', color: 'var(--sage)' }}>
                <Sparkles size={18} />
              </span>
              <div>
                <div className="small" style={{ fontWeight: 500 }}>
                  Recomandare
                </div>
                <div className="tiny muted">Ser cu niacinamidă, seara</div>
              </div>
            </div>
          </div>
          <div className="float-card" style={{ top: 200, right: -10, animationDelay: '.6s' }}>
            <div className="row" style={{ gap: 8 }}>
              <span className="chip chip-rose">Acnee ușoară</span>
              <span className="chip chip-gold">Pete</span>
            </div>
          </div>
        </div>
      </section>

      <section className="features">
        <div className="center" style={{ marginBottom: 44 }}>
          <span className="eyebrow">Cum te ajutăm</span>
          <h2 style={{ marginTop: 12, fontSize: '2.2rem' }}>Tot ce îți trebuie pentru un ten sănătos</h2>
        </div>
        <div className="grid grid-4">
          {features.map(({ icon: Icon, tint, title, text }) => (
            <div key={title} className="card card-hover">
              <div className="feature-icon" style={{ background: tint[0], color: tint[1] }}>
                <Icon />
              </div>
              <h3>{title}</h3>
              <p className="muted small" style={{ marginTop: 10 }}>
                {text}
              </p>
            </div>
          ))}
        </div>

        <div
          className="card"
          style={{
            marginTop: 56,
            padding: '44px 40px',
            background: 'linear-gradient(135deg, #2b2420 0%, #4a3a32 100%)',
            color: '#fff',
            border: 0,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: 24,
            flexWrap: 'wrap',
          }}
        >
          <div>
            <h2 style={{ color: '#fff' }}>Gata să-ți cunoști pielea?</h2>
            <p style={{ opacity: 0.75, marginTop: 8 }}>Prima analiză durează mai puțin decât o cafea.</p>
          </div>
          <Link to="/register" className="btn btn-rose btn-lg">
            Creează cont <ArrowRight />
          </Link>
        </div>
      </section>

      <footer className="landing-footer">
        <div className="row" style={{ justifyContent: 'center', gap: 8 }}>
          <ShieldCheck size={16} /> Analizele au scop informativ și nu înlocuiesc consultul unui medic dermatolog.
        </div>
      </footer>
    </div>
  );
}
