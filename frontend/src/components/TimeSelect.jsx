export default function TimeSelect({ options, placeholder, ...props }) {
  return (
    <select {...props}>
      <option value="">{placeholder}</option>
      {options.map((time) => (
        <option key={time} value={time}>{time}</option>
      ))}
    </select>
  );
}
