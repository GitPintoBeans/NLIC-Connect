import { useEffect, useState } from "react";

function NewLifePath() {
  const [steps, setSteps] = useState([]);
  const [progress, setProgress] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [updatingStep, setUpdatingStep] = useState(null);

  useEffect(() => {
    const controller = new AbortController();

    async function loadNewLifePath() {
      try {
        const [stepsResponse, progressResponse] = await Promise.all([
          fetch("http://localhost:8080/api/new-life-path/steps", {
            credentials: "include",
            signal: controller.signal,
          }),

          fetch("http://localhost:8080/api/new-life-path/progress/me", {
            credentials: "include",
            signal: controller.signal,
          }),
        ]);

        if (!stepsResponse.ok || !progressResponse.ok) {
          throw new Error("Unable to load New Life Path.");
        }

        const stepsData = await stepsResponse.json();
        const progressData = await progressResponse.json();

        if (!controller.signal.aborted) {
          setSteps(stepsData);
          setProgress(progressData);
        }
      } catch (err) {
        if (!controller.signal.aborted) {
          console.error(err);

          setError("New Life Path could not be loaded at this time.");
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      }
    }

    loadNewLifePath();

    return () => controller.abort();
  }, []);

  function isCompleted(stepId) {
    return progress.some(
      (item) => item.stepId === stepId && item.status === "COMPLETED",
    );
  }

  function isPending(stepId) {
    return progress.some(
      (item) => item.stepId === stepId && item.status === "PENDING_REVIEW",
    );
  }

  async function completeStep(stepId) {
    try {
      setUpdatingStep(stepId);
      setError("");

      // Retrieve a CSRF token for the current session.
      const csrfResponse = await fetch("http://localhost:8080/api/auth/csrf", {
        method: "GET",
        credentials: "include",
      });

      if (!csrfResponse.ok) {
        throw new Error("Unable to initialize secure progress update.");
      }

      const csrf = await csrfResponse.json();

      // Complete the step for the authenticated member.
      const response = await fetch(
        `http://localhost:8080/api/new-life-path/progress/me/${stepId}/complete`,
        {
          method: "POST",
          credentials: "include",
          headers: {
            [csrf.headerName]: csrf.token,
          },
        },
      );

      if (!response.ok) {
        throw new Error("Unable to update progress.");
      }

      const savedProgress = await response.json();

      // Update the member's progress on the page.
      setProgress((currentProgress) => {
        const existingIndex = currentProgress.findIndex(
          (item) => item.stepId === stepId,
        );

        if (existingIndex >= 0) {
          return currentProgress.map((item) =>
            item.stepId === stepId ? savedProgress : item,
          );
        }

        return [...currentProgress, savedProgress];
      });
    } catch (err) {
      console.error("New Life Path progress error:", err);
      setError("Your progress could not be updated.");
    } finally {
      setUpdatingStep(null);
    }
  }

  const completedCount = steps.filter((step) =>
    isCompleted(step.stepId),
  ).length;

  const progressPercent =
    steps.length > 0 ? Math.round((completedCount / steps.length) * 100) : 0;

  return (
    <main className="new-life-path-page">
      <section className="path-hero">
        <div className="path-hero-content">
          <p className="section-label">GROW IN YOUR FAITH</p>
          <h1>The New Life Path</h1>
          <p>
            A step-by-step journey designed to help you grow spiritually, build
            community, discover your God-given purpose, and make a difference.
          </p>
        </div>
      </section>

      <section className="path-content">
        <div className="path-intro">
          <div>
            <p className="section-label">YOUR JOURNEY</p>
            <h2>Continue Your New Life Path</h2>
          </div>

          <div className="path-progress-summary">
            <strong>{progressPercent}% Complete</strong>
            <span>
              {completedCount} of {steps.length} steps completed
            </span>
          </div>
        </div>

        <div
          className="path-progress-bar"
          role="progressbar"
          aria-label="New Life Path completion"
          aria-valuemin={0}
          aria-valuemax={100}
          aria-valuenow={progressPercent}
        >
          <div
            className="path-progress-fill"
            style={{ width: `${progressPercent}%` }}
          />
        </div>

        {error && (
          <div className="path-error" role="alert">
            {error}
          </div>
        )}

        {loading ? (
          <div className="path-loading">Loading your New Life Path...</div>
        ) : (
          <div className="path-steps">
            {steps.map((step) => {
              const completed = isCompleted(step.stepId);
              const pending = isPending(step.stepId);

              return (
                <article
                  className={`path-step-card ${completed ? "completed" : ""}`}
                  key={step.stepId}
                >
                  <div className="path-step-number">
                    {completed ? "✓" : step.stepOrder}
                  </div>

                  <div className="path-step-body">
                    <p className="path-category">{step.category}</p>

                    <h3>{step.title}</h3>

                    <p>{step.description}</p>

                    <button
                      type="button"
                      className={
                        completed
                          ? "path-completed-button"
                          : pending
                            ? "path-pending-button"
                            : "path-action-button"
                      }
                      disabled={completed || pending || updatingStep !== null}
                      onClick={() => completeStep(step.stepId)}
                    >
                      {completed
                        ? "Step Completed"
                        : pending
                          ? "Awaiting Leadership Approval"
                          : updatingStep === step.stepId
                            ? "Submitting..."
                            : "Submit for Review"}
                    </button>

                    {pending && (
                      <p className="path-review-note" role="status">
                        Your milestone has been submitted. A ministry leader
                        will review your progress.
                      </p>
                    )}
                  </div>
                </article>
              );
            })}
          </div>
        )}
      </section>
    </main>
  );
}

export default NewLifePath;
