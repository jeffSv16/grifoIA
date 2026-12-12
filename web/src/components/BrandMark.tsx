type BrandMarkProps = {
  className?: string;
};

export function BrandMark({ className }: BrandMarkProps) {
  return (
    <img
      src="/marca-texto-128.png"
      alt=""
      aria-hidden="true"
      className={className}
      draggable={false}
    />
  );
}
