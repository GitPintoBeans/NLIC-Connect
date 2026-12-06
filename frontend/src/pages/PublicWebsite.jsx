import { Link, NavLink } from "react-router-dom";
import logo from "../assets/nlic-public-logo.png";
import "./PublicWebsite.css";

const CHURCH = {
  name: "New Life in Christ Ministries",
  serviceDay: "Sunday",
  serviceTime: "11:00 AM",
  address: "2060 Grand Island Blvd",
};

const RESI_EMBED_URL = import.meta.env.VITE_RESI_EMBED_URL?.trim() || "";

function getEmbedUrl() {
  try {
    const url = new URL(RESI_EMBED_URL);

    return url.protocol === "https:" ? url.href : "";
  } catch {
    return "";
  }
}

function PublicHeader() {
  const linkClass = ({ isActive }) =>
    isActive ? "pw-nav-link active" : "pw-nav-link";

  return (
    <header className="pw-header">
      <Link className="pw-brand" to="/">
        <img src={logo} alt="New Life in Christ Ministries logo" />

        <div>
          <strong>NEW LIFE IN CHRIST</strong>
          <span>MINISTRIES</span>
        </div>
      </Link>

      <nav className="pw-navigation" aria-label="Public website navigation">
        <NavLink to="/" end className={linkClass}>
          HOME
        </NavLink>

        <NavLink to="/about" className={linkClass}>
          ABOUT US
        </NavLink>

        <NavLink to="/watch" className={linkClass}>
          WATCH LIVE
        </NavLink>
      </nav>

      <div className="pw-header-actions">
        <Link className="pw-secondary" to="/login">
          Login
        </Link>

        <Link className="pw-login" to="/register">
          Register
        </Link>
      </div>
    </header>
  );
}

function PublicFooter() {
  return (
    <footer className="pw-footer">
      <div className="pw-footer-grid">
        <div>
          <div className="pw-footer-brand">
            <img src={logo} alt="New Life in Christ Ministries" />

            <h3>{CHURCH.name}</h3>
          </div>

          <p>
            Leading people to know God, find freedom, discover purpose, and make
            a difference.
          </p>
        </div>

        <div>
          <h3>Join Us</h3>

          <p>
            {CHURCH.serviceDay} at {CHURCH.serviceTime}
          </p>

          <p>{CHURCH.address}</p>
        </div>

        <div>
          <h3>Quick Links</h3>

          <Link to="/about">About Our Church</Link>
          <Link to="/watch">Watch Live</Link>
          <Link to="/dashboard">Member Dashboard</Link>
          <Link to="/register">Create an Account</Link>
        </div>
      </div>

      <div className="pw-footer-bottom">
        New Life in Christ Ministries · NLIC Connect
      </div>
    </footer>
  );
}

function PublicHome() {
  const ministries = [
    {
      number: "01",
      title: "Grow in Your Faith",
      description:
        "Discover a community dedicated to worship, prayer, discipleship, and spiritual growth.",
      link: "/about",
      action: "Learn About Us",
    },
    {
      number: "02",
      title: "Find Community",
      description:
        "Build meaningful relationships through church activities, fellowship, and shared experiences.",
      link: "/events",
      action: "Member Events",
    },
    {
      number: "03",
      title: "Serve With Purpose",
      description:
        "Use your gifts to serve others and make a difference in our church and community.",
      link: "/volunteer",
      action: "Member Volunteer Opportunities",
    },
  ];

  return (
    <>
      <section className="pw-hero">
        <div className="pw-hero-content">
          <span className="pw-eyebrow">NEW LIFE IN CHRIST MINISTRIES</span>

          <h1>
            WELCOME
            <span className="pw-home-accent">HOME.</span>
          </h1>

          <p>
            A place to know God, find freedom, discover purpose, and make a
            difference.
          </p>

          <div className="pw-actions">
            <Link className="pw-primary" to="/watch">
              ▶ Watch Live
            </Link>

            <Link className="pw-secondary" to="/about">
              Plan Your Visit
            </Link>
          </div>
        </div>

        <a className="pw-scroll-indicator" href="#who-we-are">
          <span aria-hidden="true">⌄</span>
          SCROLL TO EXPLORE
        </a>
      </section>

      <section
        className="pw-service-strip"
        aria-label="Church service information"
      >
        <div>
          <span>WORSHIP WITH US</span>
          <strong>
            {CHURCH.serviceDay} at {CHURCH.serviceTime}
          </strong>
        </div>

        <div>
          <span>OUR LOCATION</span>
          <strong>{CHURCH.address}</strong>
        </div>

        <Link to="/about">Plan Your Visit →</Link>
      </section>

      <section id="who-we-are" className="pw-section pw-welcome">
        <span className="pw-eyebrow">WHO WE ARE</span>

        <h2>
          Leading people to know God, find freedom, discover purpose, and make a
          difference.
        </h2>

        <p>
          We exist to love God, love people, and help every person become a
          fully devoted follower of Jesus Christ.
        </p>

        <Link className="pw-outline" to="/about">
          Learn More About Us →
        </Link>
      </section>

      <section className="pw-section">
        <div className="pw-section-heading">
          <span className="pw-eyebrow">FAITH IN ACTION</span>

          <h2>Find Your Place</h2>

          <p>Connect with the life and ministry of our church.</p>
        </div>

        <div className="pw-card-grid">
          {ministries.map((ministry) => (
            <article className="pw-card" key={ministry.number}>
              <span className="pw-card-number">{ministry.number}</span>

              <h3>{ministry.title}</h3>

              <p>{ministry.description}</p>

              <Link className="pw-text-link" to={ministry.link}>
                {ministry.action} →
              </Link>
            </article>
          ))}
        </div>

        <p className="pw-small-note">
          Member events and volunteer registrations require a NLIC Connect
          account.
        </p>
      </section>

      <section className="pw-path-banner">
        <div className="pw-path-intro">
          <span className="pw-eyebrow">GROW IN YOUR FAITH</span>

          <h2>The New Life Path</h2>

          <p>
            A step-by-step journey designed to help you grow spiritually, build
            community, and live out your God-given purpose.
          </p>

          <Link className="pw-primary" to="/new-life-path">
            Explore Your Path →
          </Link>
        </div>

        <div className="pw-path-steps">
          {[
            ["01", "Know God"],
            ["02", "Find Freedom"],
            ["03", "Discover Purpose"],
            ["04", "Make a Difference"],
          ].map(([number, title]) => (
            <div className="pw-path-step" key={number}>
              <div className="pw-path-circle">{number}</div>

              <strong>{title}</strong>
            </div>
          ))}
        </div>
      </section>

      <section className="pw-watch-banner">
        <div>
          <span className="pw-eyebrow">WORSHIP WHEREVER YOU ARE</span>

          <h2>Join Us Online</h2>

          <p>Connect with our church through online worship and ministry.</p>

          <Link className="pw-primary" to="/watch">
            Watch Live
          </Link>
        </div>

        <div className="pw-scripture">
          <blockquote>
            “For where two or three gather in my name, there am I with them.”
          </blockquote>

          <span>Matthew 18:20</span>
        </div>
      </section>

      <section className="pw-section pw-connect">
        <span className="pw-eyebrow">NLIC CONNECT</span>

        <h2>Stay Connected Beyond Sunday</h2>

        <p>
          Access your New Life Path, upcoming events, prayer requests, and
          volunteer opportunities through our member portal.
        </p>

        <div className="pw-actions">
          <Link className="pw-primary" to="/login">
            Member Login
          </Link>

          <Link className="pw-outline" to="/register">
            Create an Account
          </Link>
        </div>
      </section>
    </>
  );
}

function PublicAbout() {
  return (
    <>
      <section className="pw-inner-hero">
        <span className="pw-eyebrow">OUR CHURCH</span>

        <h1>About New Life in Christ</h1>

        <p>
          A community centered on Jesus Christ, spiritual growth, and serving
          others.
        </p>
      </section>

      <section className="pw-section">
        <div className="pw-card-grid">
          <article className="pw-card">
            <span className="pw-eyebrow">FAITH</span>

            <h3>Growing in Christ</h3>

            <p>
              We encourage spiritual growth through worship, prayer, and
              discipleship.
            </p>
          </article>

          <article className="pw-card">
            <span className="pw-eyebrow">COMMUNITY</span>

            <h3>Life Together</h3>

            <p>
              We value fellowship, meaningful relationships, and supporting one
              another.
            </p>
          </article>

          <article className="pw-card">
            <span className="pw-eyebrow">SERVICE</span>

            <h3>Serving Others</h3>

            <p>
              We encourage members to use their gifts to serve the church and
              community.
            </p>
          </article>
        </div>
      </section>

      <section className="pw-section pw-visit">
        <span className="pw-eyebrow">PLAN YOUR VISIT</span>

        <h2>Come Worship With Us</h2>

        <div className="pw-visit-grid">
          <article className="pw-card">
            <h3>Sunday Worship</h3>

            <p>{CHURCH.serviceTime}</p>
          </article>

          <article className="pw-card">
            <h3>Church Location</h3>

            <p>{CHURCH.address}</p>
          </article>
        </div>

        <p>We look forward to welcoming you and worshipping together.</p>

        <Link className="pw-primary" to="/watch">
          Join Us Online
        </Link>
      </section>
    </>
  );
}

function PublicWatch() {
  const embedUrl = getEmbedUrl();

  return (
    <>
      <section className="pw-inner-hero">
        <span className="pw-eyebrow">NLIC ONLINE</span>

        <h1>Watch Live</h1>

        <p>
          Join New Life in Christ Ministries online for worship and ministry.
        </p>
      </section>

      <section className="pw-section pw-watch-section">
        <div className="pw-section-heading">
          <span className="pw-eyebrow">ONLINE WORSHIP</span>

          <h2>Church Livestream</h2>

          <p>Sunday worship begins at {CHURCH.serviceTime}.</p>
        </div>

        <div className="pw-player">
          {embedUrl ? (
            <iframe
              src={embedUrl}
              title="New Life in Christ Ministries livestream"
              allow="autoplay; fullscreen; picture-in-picture; encrypted-media"
              allowFullScreen
              referrerPolicy="strict-origin-when-cross-origin"
            />
          ) : (
            <div className="pw-player-unavailable">
              <span aria-hidden="true">▶</span>

              <h3>Livestream Unavailable</h3>

              <p>
                Online viewing is not currently configured. Please check back
                later.
              </p>
            </div>
          )}
        </div>

        {embedUrl && (
          <p className="pw-small-note">
            Having trouble viewing the player?{" "}
            <a href={embedUrl} target="_blank" rel="noopener noreferrer">
              Open the video player directly.
            </a>
          </p>
        )}

        <div className="pw-watch-details">
          <div>
            <h3>Worship With Us</h3>

            <p>Sunday at {CHURCH.serviceTime}</p>
          </div>

          <Link className="pw-outline" to="/about">
            Plan an In-Person Visit
          </Link>
        </div>

        <p className="pw-small-note">
          Video delivery is provided by Resi when the church's streaming channel
          is configured.
        </p>
      </section>
    </>
  );
}

/**
 * Public church website and livestream entry point.
 * Public pages do not request protected member data.
 *
 * @author James Pinto
 */
export default function PublicWebsite({ page = "home" }) {
  return (
    <div className="public-website">
      <PublicHeader />

      <main className="pw-main">
        {page === "about" ? (
          <PublicAbout />
        ) : page === "watch" ? (
          <PublicWatch />
        ) : (
          <PublicHome />
        )}
      </main>

      <PublicFooter />
    </div>
  );
}
