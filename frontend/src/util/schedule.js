import { toIsoDate } from "../dashboard/shared";

export const OPENING_TIME = "08:00";
export const CLOSING_TIME = "20:00";

// Returns an error message, or an empty string when the period is valid.
export function validateSchedule({ date, startTime, endTime }) {
  if (startTime >= endTime) {
    return "End time must be later than start time.";
  }
  if (startTime < OPENING_TIME || endTime > CLOSING_TIME) {
    return `The gym is only open from ${OPENING_TIME} to ${CLOSING_TIME}.`;
  }
  if (hasStarted(date, startTime)) {
    return "The date and time must be in the future.";
  }
  return "";
}

const TIME_STEP_MINUTES = 15;

const toMinutes = (time) => {
  const [hours, minutes] = time.split(":").map(Number);
  return hours * 60 + minutes;
};

const toTime = (total) =>
  `${String(Math.floor(total / 60)).padStart(2, "0")}:${String(total % 60).padStart(2, "0")}`;

// Every selectable time while the gym is open, both ends included.
const TIMES = [];
for (let t = toMinutes(OPENING_TIME); t <= toMinutes(CLOSING_TIME); t += TIME_STEP_MINUTES) {
  TIMES.push(toTime(t));
}

export function hasStarted(date, time) {
  return new Date(`${date}T${time}`) <= new Date();
}

export function clampToOpeningHours(time) {
  if (time < OPENING_TIME) return OPENING_TIME;
  return time > CLOSING_TIME ? CLOSING_TIME : time;
}

// Clears a start time that has already passed on the form's date.
export function dropPastStart(form) {
  return form.startTime && hasStarted(form.date, form.startTime)
    ? { ...form, startTime: "" }
    : form;
}

// Valid choices for each field; without a date, only the opening hours apply. A saved time outside the 15-minute steps is kept.
export function getTimeOptions({ date, startTime, endTime }) {
  const withCurrent = (current) =>
    current && current === clampToOpeningHours(current) && !TIMES.includes(current)
      ? [...TIMES, current].sort()
      : TIMES;

  const starts = withCurrent(startTime)
    .filter((time) => time < CLOSING_TIME && !hasStarted(date, time));

  return {
    canAdd: starts.length > 0,
    starts: starts.filter((time) => !endTime || time < endTime),
    ends: withCurrent(endTime)
      .filter((time) => time > (startTime || starts[0] || CLOSING_TIME)),
  };
}

export const getMinDate = () => toIsoDate();
