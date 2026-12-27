import { useMemo, useState } from "react";
import "./memberPicker.css";

const MEMBER_PAGE_SIZE = 10;

// Searchable member directory. `value` is the selected member id as a string ("" when none).
export default function MemberPicker({ members, loading = false, disabled = false, value, onChange }) {
  const [memberSearch, setMemberSearch] = useState("");
  const [memberPage, setMemberPage] = useState(1);

  const filteredMembers = useMemo(() => {
    const query = memberSearch.trim().toLocaleLowerCase();

    return members
      .filter((member) => {
        if (!query) return true;

        return [
          member.id,
          member.firstName,
          member.lastName,
          member.email,
          member.telephone
        ]
          .filter((value) => value != null)
          .join(" ")
          .toLocaleLowerCase()
          .includes(query);
      })
      .sort((a, b) =>
        `${a.lastName ?? ""} ${a.firstName ?? ""}`.localeCompare(
          `${b.lastName ?? ""} ${b.firstName ?? ""}`
        )
      );
  }, [members, memberSearch]);

  const totalMemberPages = Math.max(
    1,
    Math.ceil(filteredMembers.length / MEMBER_PAGE_SIZE)
  );
  const currentMemberPage = Math.min(memberPage, totalMemberPages);
  const pagedMembers = filteredMembers.slice(
    (currentMemberPage - 1) * MEMBER_PAGE_SIZE,
    currentMemberPage * MEMBER_PAGE_SIZE
  );

  const selectedMember = members.find(
    (member) => String(member.id) === value
  );

  function selectMember(memberId) {
    setMemberSearch("");
    setMemberPage(1);
    onChange(memberId);
  }

  return selectedMember ? (
    <div className="member-picker-selected">
      <div>
        <strong>
          {selectedMember.firstName} {selectedMember.lastName}
        </strong>
        <span>{selectedMember.email}</span>
        <span>Member #{selectedMember.id}</span>
      </div>
      <button
        className="member-picker-change"
        disabled={disabled}
        onClick={() => selectMember("")}
        type="button"
      >
        Change member
      </button>
    </div>
  ) : (
    <div className="member-picker">
      <label htmlFor="member-picker-input">Search members</label>
      <div className="member-picker-search">
        <span aria-hidden="true">⌕</span>
        <input
          autoComplete="off"
          disabled={loading}
          id="member-picker-input"
          onChange={(event) => {
            setMemberSearch(event.target.value);
            setMemberPage(1);
          }}
          placeholder="Search by name, email, phone or ID..."
          type="search"
          value={memberSearch}
        />
      </div>
      {loading && (
        <p role="status">Loading members...</p>
      )}
      {!loading && (
        <section
          aria-label="Member directory"
          className="member-picker-directory"
        >
          <div className="member-picker-directory-header">
            <h2>Members</h2>
            <span>
              {filteredMembers.length} result{filteredMembers.length === 1 ? "" : "s"}
            </span>
          </div>

          {filteredMembers.length === 0 ? (
            <p className="member-picker-empty">
              {memberSearch.trim()
                ? "No members match your search."
                : "There are no registered members yet."}
            </p>
          ) : (
            <>
              <div className="member-picker-table-scroll">
                <table className="member-picker-table">
                  <thead>
                    <tr>
                      <th scope="col">Member</th>
                      <th scope="col">Email</th>
                      <th scope="col">Telephone</th>
                      <th scope="col">ID</th>
                      <th scope="col">
                        <span className="member-picker-sr-only">Actions</span>
                      </th>
                    </tr>
                  </thead>
                  <tbody>
                    {pagedMembers.map((member) => {
                      const fullName = `${member.firstName ?? ""} ${member.lastName ?? ""}`.trim();
                      const initials = `${member.firstName?.[0] ?? ""}${member.lastName?.[0] ?? ""}`.toUpperCase();
                      return (
                        <tr key={member.id}>
                          <td>
                            <div className="member-picker-person">
                              <span aria-hidden="true" className="member-picker-avatar">
                                {initials || "?"}
                              </span>
                              <span>{fullName || "Unnamed member"}</span>
                            </div>
                          </td>
                          <td>{member.email || "—"}</td>
                          <td>{member.telephone || "—"}</td>
                          <td>#{member.id}</td>
                          <td>
                            <button
                              aria-label={`Select ${fullName || `member ${member.id}`}`}
                              className="member-picker-select"
                              onClick={() => selectMember(String(member.id))}
                              type="button"
                            >
                              Select
                            </button>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>

              <footer className="member-picker-pagination">
                <span>
                  Showing {(currentMemberPage - 1) * MEMBER_PAGE_SIZE + 1}–
                  {Math.min(currentMemberPage * MEMBER_PAGE_SIZE, filteredMembers.length)}
                  {" "}of {filteredMembers.length}
                </span>
                <div>
                  <button
                    disabled={currentMemberPage === 1}
                    onClick={() => setMemberPage(currentMemberPage - 1)}
                    type="button"
                  >
                    Previous
                  </button>
                  <span>Page {currentMemberPage} of {totalMemberPages}</span>
                  <button
                    disabled={currentMemberPage === totalMemberPages}
                    onClick={() => setMemberPage(currentMemberPage + 1)}
                    type="button"
                  >
                    Next
                  </button>
                </div>
              </footer>
            </>
          )}
        </section>
      )}
    </div>
    );
}
