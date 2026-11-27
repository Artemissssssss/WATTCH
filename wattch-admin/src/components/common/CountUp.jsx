import { useEffect, useRef, useState } from "react";

const NUMBER_PATTERN = /-?\d[\d,]*(?:\.\d+)?/;

function parseValue(text) {
  const match = text.match(NUMBER_PATTERN);
  if (!match) return null;

  const raw = match[0];
  const target = Number(raw.replace(/,/g, ""));
  if (!Number.isFinite(target)) return null;

  return {
    target,
    prefix: text.slice(0, match.index),
    suffix: text.slice(match.index + raw.length),
    decimals: raw.includes(".") ? raw.split(".")[1].length : 0,
    grouped: raw.includes(","),
  };
}

/**
 * Counts a formatted value (for example "1,240.5 kWh") up to its final
 * number. Text that has no number in it is rendered unchanged, and screen
 * readers always get the final value.
 */
export function CountUp({ value, duration = 900 }) {
  const text = String(value ?? "");
  const parsed = parseValue(text);
  const target = parsed ? parsed.target : null;

  const [current, setCurrent] = useState(0);
  const fromRef = useRef(0);

  useEffect(() => {
    if (target === null) return undefined;

    const reduceMotion = window.matchMedia(
      "(prefers-reduced-motion: reduce)"
    ).matches;
    const span = reduceMotion ? 0 : duration;
    const from = fromRef.current;

    let frame = 0;
    let start;

    const tick = (now) => {
      if (start === undefined) start = now;

      const progress = span === 0 ? 1 : Math.min((now - start) / span, 1);
      const eased = 1 - Math.pow(1 - progress, 3);
      const next = from + (target - from) * eased;

      fromRef.current = next;
      setCurrent(next);

      if (progress < 1) frame = requestAnimationFrame(tick);
    };

    frame = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(frame);
  }, [target, duration]);

  if (!parsed) return text;

  const formatted = current.toLocaleString("en-PH", {
    minimumFractionDigits: parsed.decimals,
    maximumFractionDigits: parsed.decimals,
    useGrouping: parsed.grouped,
  });

  return (
    <>
      <span aria-hidden="true">
        {parsed.prefix}
        {formatted}
        {parsed.suffix.trim() && (
          <span className="count-suffix">{parsed.suffix}</span>
        )}
      </span>
      <span className="sr-only">{text}</span>
    </>
  );
}
