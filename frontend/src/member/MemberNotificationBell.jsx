import { useEffect, useState } from "react";
import { Dropdown, DropdownMenu, DropdownToggle } from "reactstrap";
import { FiBell } from "react-icons/fi";
import {
  getMyNotifications,
  markNotificationAsRead,
} from "../services/memberNotificationService";
import "./MemberNotificationBell.css";

function getErrorMessage(error) {
  if (error.response?.status === 401) {
    return "Your session has expired. Please sign in again.";
  }

  if (error.response?.status === 403) {
    return "You do not have permission to view notifications.";
  }

  return error.response?.data?.message
    || "Unable to load notifications. Please try again.";
}

function formatDate(value) {
  if (!value) return "";

  return new Date(value).toLocaleString(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  });
}

function formatClassSchedule(classDate, classStartTime) {
  if (!classDate) return "";

  const startTime = classStartTime || "00:00:00";
  return new Date(`${classDate}T${startTime}`).toLocaleString(undefined, {
    dateStyle: "medium",
    timeStyle: "short",
  });
}

export default function MemberNotificationBell() {
  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [isOpen, setIsOpen] = useState(false);
  const [markingId, setMarkingId] = useState(null);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;

    async function loadNotifications(showLoading = false) {
      if (showLoading) {
        setLoading(true);
      }
      setError("");

      try {
        const data = await getMyNotifications();
        if (!Array.isArray(data)) {
          throw new Error("Invalid notifications response");
        }
        if (active) {
          setNotifications(data);
        }
      } catch (requestError) {
        if (active) {
          setError(getErrorMessage(requestError));
        }
      } finally {
        if (active && showLoading) {
          setLoading(false);
        }
      }
    }

    loadNotifications(true);
    const intervalId = window.setInterval(
      () => loadNotifications(),
      60_000,
    );

    function refreshOnFocus() {
      loadNotifications();
    }

    window.addEventListener("focus", refreshOnFocus);
    return () => {
      active = false;
      window.clearInterval(intervalId);
      window.removeEventListener("focus", refreshOnFocus);
    };
  }, [reloadKey]);

  const unreadCount = notifications.filter(
    (notification) => !notification.read,
  ).length;

  async function handleMarkAsRead(notificationId) {
    setMarkingId(notificationId);
    setError("");

    try {
      await markNotificationAsRead(notificationId);
      setNotifications((current) =>
        current.map((notification) =>
          notification.id === notificationId
            ? { ...notification, read: true }
            : notification,
        ),
      );
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    } finally {
      setMarkingId(null);
    }
  }

  return (
    <Dropdown
      isOpen={isOpen}
      toggle={() => setIsOpen((open) => !open)}
      className="member-notification-dropdown"
    >
      <DropdownToggle
        tag="button"
        type="button"
        className="member-notification-toggle"
        aria-label={
          unreadCount > 0
            ? `Notifications, ${unreadCount} unread`
            : "Notifications"
        }
        aria-expanded={isOpen}
      >
        <FiBell aria-hidden="true" />
        {unreadCount > 0 && (
          <span className="member-notification-badge" aria-hidden="true">
            {unreadCount > 99 ? "99+" : unreadCount}
          </span>
        )}
      </DropdownToggle>

      <DropdownMenu end className="member-notification-menu">
        <section
          className="member-notification-panel"
          aria-label="Notifications"
        >
          <header className="member-notification-header">
            <h2>Notifications</h2>
            {unreadCount > 0 && (
              <span role="status">
                {unreadCount} new
              </span>
            )}
          </header>

          {error && (
            <div className="member-notification-error" role="alert">
              <span>{error}</span>
              <button
                type="button"
                onClick={() => setReloadKey((key) => key + 1)}
                disabled={loading}
              >
                Retry
              </button>
            </div>
          )}

          {loading ? (
            <p className="member-notification-message" role="status">
              Loading notifications...
            </p>
          ) : notifications.length === 0 ? (
            <p className="member-notification-message">
              You have no notifications.
            </p>
          ) : (
            <ul className="member-notification-list">
              {notifications.map((notification) => (
                <li
                  key={notification.id}
                  className={
                    notification.read
                      ? "member-notification-item"
                      : "member-notification-item unread"
                  }
                >
                  <p>{notification.message}</p>
                  <p className="member-notification-class">
                    {notification.className}
                    {" · "}
                    {formatClassSchedule(
                      notification.classDate,
                      notification.classStartTime,
                    )}
                  </p>
                  <time dateTime={notification.createdAt}>
                    {formatDate(notification.createdAt)}
                  </time>
                  {!notification.read && (
                    <button
                      type="button"
                      onClick={(event) => {
                        event.stopPropagation();
                        handleMarkAsRead(notification.id);
                      }}
                      disabled={markingId === notification.id}
                    >
                      {markingId === notification.id
                        ? "Saving..."
                        : "Mark as read"}
                    </button>
                  )}
                </li>
              ))}
            </ul>
          )}
        </section>
      </DropdownMenu>
    </Dropdown>
  );
}
