import { validateSchedule } from "./schedule";

test.each([
  ["2099-01-05", "08:00", "20:00", ""],
  ["2020-01-05", "10:00", "11:00", "The date and time must be in the future."],
  ["2099-01-05", "07:30", "09:00", "The gym is only open from 08:00 to 20:00."],
  ["2099-01-05", "19:00", "20:30", "The gym is only open from 08:00 to 20:00."],
  ["2099-01-05", "11:00", "10:00", "End time must be later than start time."],
])("validates %s %s-%s", (date, startTime, endTime, expected) => {
  expect(validateSchedule({ date, startTime, endTime })).toBe(expected);
});
