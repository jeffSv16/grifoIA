type BrandMarkProps = {
  className?: string;
};

export function BrandMark({ className }: BrandMarkProps) {
  return (
    <svg
      className={className}
      viewBox="0 0 64 64"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      aria-hidden="true"
    >
      <g stroke="currentColor" strokeWidth="3.2" strokeLinejoin="round" strokeLinecap="round">
        <path d="M40 8 L54 22 L34 42 L20 28 Z" fill="#111111" />
        <path
          d="M44 12 L50 18"
          stroke="#ffffff"
          strokeWidth="2.4"
          opacity="0.4"
        />
        <path d="M20 28 L34 42 L28 48 L14 34 Z" fill="#111111" />
        <path d="M14 34 L28 48 L22 56 L6 40 Z" fill="#F5E642" />
      </g>
    </svg>
  );
}
