/** In place of a box: what scrolls under the player at the lower edge blurs and fades away. */
export function SoftEdge() {
  return (
    <span
      aria-hidden
      className="pointer-events-none absolute inset-x-0 -top-6 bottom-0 -z-10 bg-page/70 mask-t-from-75% mask-t-to-100% backdrop-blur-[20px]"
    />
  );
}
