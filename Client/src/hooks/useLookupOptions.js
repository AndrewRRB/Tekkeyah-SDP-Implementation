import { useEffect, useMemo, useState } from 'react';
import { lookupService } from '../services/lookupService';

/**
 * The choices of a form, cut down to the ones the admin keeps active in a lookup table.
 * options: [{ value, title, ... }], where value is the server's kind (CARD, FUNDRAISER, ...).
 * Each one gets `name` (the admin's name for it) and `details` (the extra columns of the table).
 * If the table can't be loaded every option stays; the server still refuses an inactive one.
 */
export function useLookupOptions(type, options) {
  const [active, setActive] = useState(null);

  useEffect(() => {
    let isCurrent = true;
    lookupService
      .getActive(type)
      .then((entries) => isCurrent && setActive(entries))
      .catch(() => {});
    return () => {
      isCurrent = false;
    };
  }, [type]);

  return useMemo(
    () =>
      options.flatMap((option) => {
        const entry = active?.find((e) => e.kind === option.value);
        if (active && !entry) return [];
        return [{ ...option, name: entry?.name ?? option.title, details: entry?.details ?? {} }];
      }),
    [active, options],
  );
}

/** The user's choice, or the first option when that choice is not offered (any more). */
export const pickOption = (options, value) => options.find((o) => o.value === value) ?? options[0];
