import { Fragment } from "react";
import { GENDERS } from "@/lib/words/words";

/** "der m · die f · das n": what the colours and markers in the lyrics mean. */
export function GenderLegend() {
  return (
    <p className="text-label text-ink-muted">
      <span className="sr-only">Nouns show their gender: </span>
      {Object.values(GENDERS).map(({ article, marker, name, color }, i) => (
        <Fragment key={article}>
          {i > 0 && <span aria-hidden> · </span>}
          <span className={color}>
            <span lang="de">{article}</span> <span aria-hidden className="font-semibold">{marker}</span>
            <span className="sr-only">{name}{i < 2 && ", "}</span>
          </span>
        </Fragment>
      ))}
    </p>
  );
}
