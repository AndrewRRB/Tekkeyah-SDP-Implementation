/**
 * Choices and demo records for the Volunteer Hub.
 * SKILLS and EVENT_TYPES mirror the server; the pages cut them down to what the admin
 * keeps active in the Skill and Event type lookup tables (see useVolunteerLookups).
 * The demo records are only shown when the Spring server cannot be reached.
 */
export const SKILLS = [
  { value: 'COOKING', title: 'Cooking' },
  { value: 'DRIVING', title: 'Driving' },
  { value: 'FIRST_AID', title: 'First aid' },
  { value: 'TEACHING', title: 'Teaching' },
];

/** value: the lookup kind; title: the event's own type name, which preferences store. */
export const EVENT_TYPES = [
  { value: 'FUNDRAISER', title: 'Fundraiser' },
  { value: 'OUTREACH', title: 'Outreach' },
  { value: 'WORKSHOP', title: 'Workshop' },
];

export const MATCHING_ORDERS = [
  { value: 'preferred', label: 'Preferred First', hint: 'Volunteers who like this event type are asked first' },
  { value: 'nearest', label: 'Nearest First', hint: 'Closest volunteers are asked first' },
];

export const skillLabel = (value) => SKILLS.find((s) => s.value === value)?.title || value;

export const DEMO_VOLUNTEERS = [
  {
    userId: 1,
    name: 'Mona Fathy',
    available: true,
    skills: ['DRIVING', 'COOKING'],
    roleTitle: 'Volunteer, Driver, Cook',
    roles: ['DRIVER', 'COOK'],
    responsibilities: [
      'Attend assigned events',
      "Follow the event coordinator's instructions",
      'Transport donations and supplies',
      'Drive volunteers and beneficiaries to outreach sites',
      'Prepare meals for outreach events',
      'Keep the kitchen clean and food-safe',
    ],
    permissions: ['VIEW_EVENTS', 'DRIVE_VEHICLE', 'MANAGE_KITCHEN'],
    totalHours: 14.5,
    preferredEventTypes: ['Workshop'],
    location: { address: 'Road 9', city: 'Cairo', latitude: 29.9602, longitude: 31.2569 },
    taskIds: [1],
  },
  {
    userId: 2,
    name: 'Karim Adel',
    available: true,
    skills: ['COOKING'],
    roleTitle: 'Volunteer, Cook',
    roles: ['COOK'],
    responsibilities: [
      'Attend assigned events',
      "Follow the event coordinator's instructions",
      'Prepare meals for outreach events',
      'Keep the kitchen clean and food-safe',
    ],
    permissions: ['VIEW_EVENTS', 'MANAGE_KITCHEN'],
    totalHours: 6,
    preferredEventTypes: [],
    location: { address: 'Korba', city: 'Cairo', latitude: 30.0911, longitude: 31.3225 },
    taskIds: [],
  },
];

export const DEMO_TASKS = [
  {
    id: 1,
    title: 'Cook lunch for 80 families',
    eventId: 3,
    eventTitle: 'Healthy Cooking Workshop',
    eventType: 'Workshop',
    requiredSkills: ['COOKING'],
    slots: 3,
    assigneeUserIds: [1],
    completed: false,
    location: { address: 'Abbas El Akkad', city: 'Cairo', latitude: 30.0566, longitude: 31.3301 },
  },
  {
    id: 2,
    title: 'Deliver food parcels to District 4',
    eventId: null,
    eventTitle: null,
    eventType: null,
    requiredSkills: ['DRIVING'],
    slots: 2,
    assigneeUserIds: [],
    completed: false,
    location: { address: 'Haram St.', city: 'Giza', latitude: 29.987, longitude: 31.2118 },
  },
];

export const DEMO_MATCHES = {
  preferred: [
    { rank: 1, userId: 1, name: 'Mona Fathy', roleTitle: 'Volunteer, Driver, Cook', distanceKm: 12.8, prefersEventType: true },
    { rank: 2, userId: 2, name: 'Karim Adel', roleTitle: 'Volunteer, Cook', distanceKm: 3.9, prefersEventType: false },
  ],
  nearest: [
    { rank: 1, userId: 2, name: 'Karim Adel', roleTitle: 'Volunteer, Cook', distanceKm: 3.9, prefersEventType: false },
    { rank: 2, userId: 1, name: 'Mona Fathy', roleTitle: 'Volunteer, Driver, Cook', distanceKm: 12.8, prefersEventType: true },
  ],
};

export const DEMO_SHIFTS = [
  {
    id: 1,
    taskId: 1,
    taskTitle: 'Cook lunch for 80 families',
    volunteerUserId: 1,
    start: '2027-01-10T10:00:00',
    end: '2027-01-10T13:30:00',
    hours: 3.5,
    hoursLogged: false,
  },
];

export const DEMO_PROGRAMS = [
  { id: 1, name: 'Winter Food Parcels', beneficiaryUserIds: [5, 6] },
  { id: 2, name: 'School Kits 2027', beneficiaryUserIds: [6] },
];

export const DEMO_DISTRIBUTIONS = [
  {
    id: 1,
    programId: 1,
    programName: 'Winter Food Parcels',
    beneficiaryUserId: 5,
    beneficiaryName: 'Hoda Samir',
    resource: 'Food parcel',
    quantity: 2,
    distributedAt: '2026-12-01T09:00:00',
  },
  {
    id: 2,
    programId: 2,
    programName: 'School Kits 2027',
    beneficiaryUserId: 6,
    beneficiaryName: 'Ali Mahmoud',
    resource: 'School kit',
    quantity: 3,
    distributedAt: '2026-12-15T11:30:00',
  },
];

/** "2027-01-10T10:00:00" -> "Jan 10, 2027, 10:00 AM" */
export const formatDateTime = (value) => {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return value;
  return d.toLocaleString('en-US', {
    month: 'short', day: 'numeric', year: 'numeric', hour: 'numeric', minute: '2-digit',
  });
};

export const formatLocation = (location) => {
  if (!location) return 'No location set';
  return [location.address, location.city].filter(Boolean).join(', ') || 'No location set';
};
