/**
 * ShopSphere logo: a lime sphere crossed by a tilted orbit, with a terracotta "planet" riding the orbit.
 * The orbit stands for "everything in one place"; the planet is the order on its way to you.
 */
export function LogoMark({ size = 36, animated = true }) {
  return (
    <svg width={size} height={size} viewBox="0 0 64 64" className={`logo-mark ${animated ? 'animated' : ''}`} aria-hidden="true">
      <circle cx="32" cy="32" r="30.5" fill="#141413" />
      <circle cx="32" cy="32" r="17" fill="#c8f031" stroke="#141413" strokeWidth="2" />
      <path d="M15 32a17 17 0 0 0 34 0" fill="#b5dd1d" opacity=".55" />
      <g className="orbit">
        <ellipse cx="32" cy="32" rx="27" ry="9.5" fill="none" stroke="#f4efe6" strokeWidth="2.4" transform="rotate(-24 32 32)" />
        <circle cx="55.5" cy="21.6" r="5" fill="#e2562f" stroke="#141413" strokeWidth="2" />
      </g>
      <path d="M21 25.5c2.2-3.6 6-5.8 10.4-6" fill="none" stroke="#fff" strokeWidth="2.6" strokeLinecap="round" opacity=".85" />
    </svg>
  );
}

export default function Logo({ size = 36, light = false }) {
  return (
    <span className={`logo ${light ? 'light' : ''}`}>
      <LogoMark size={size} />
      <span className="logo-word">shop<i>sphere</i></span>
    </span>
  );
}
