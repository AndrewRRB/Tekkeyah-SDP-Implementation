import { useLookupOptions } from './useLookupOptions';
import { EVENT_TYPES, SKILLS } from '../data/volunteerPresets';

/**
 * The skills and event types a volunteer form offers: only the ones the admin keeps
 * active in the Skill and Event type lookup tables, under the admin's names.
 * skills:     [{ value: 'COOKING', name: 'Cooking' }]
 * eventTypes: [{ value: 'Workshop', name: 'Workshop' }]   (value is what preferences store)
 */
export function useVolunteerLookups() {
  const skills = useLookupOptions('SKILL', SKILLS);
  const eventTypes = useLookupOptions('EVENT_TYPE', EVENT_TYPES).map((t) => ({ ...t, value: t.title }));
  return { skills, eventTypes };
}

/** The options to show as chips: every active one, plus any the user already has that was since turned off. */
export const withChosen = (options, chosen, labelOf = (v) => v) => [
  ...options,
  ...chosen.filter((v) => !options.some((o) => o.value === v)).map((v) => ({ value: v, name: labelOf(v) })),
];
