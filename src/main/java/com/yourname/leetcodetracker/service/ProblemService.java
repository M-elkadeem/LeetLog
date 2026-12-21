package com.yourname.leetcodetracker.service;

import com.yourname.leetcodetracker.model.Difficulty;
import com.yourname.leetcodetracker.model.Problem;
import com.yourname.leetcodetracker.model.Topic;
import com.yourname.leetcodetracker.repository.ProblemRepository;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * All business logic lives here, not in Problem (which only enforces its
 * OWN internal invariants) and not in ProblemRepository (which only knows
 * how to get bytes on and off disk). "Is this number already taken" and
 * "what's my current streak" are rules ABOUT the collection of problems,
 * which is exactly the kind of thing a service layer exists for.
 *
 * ProblemService depends on the ProblemRepository INTERFACE, injected
 * through the constructor, not on JsonProblemRepository or
 * SerializedProblemRepository directly. That one line is "where the
 * switch between the two implementations happens" that the plan asked
 * for — whoever constructs a ProblemService just passes a different
 * ProblemRepository instance, and nothing in this class changes.
 */
public class ProblemService {

    private final ProblemRepository repository;

    public ProblemService(ProblemRepository repository) {
        this.repository = repository;
    }

    public Problem addProblem(Problem problem) {
        if (repository.findByNumber(problem.getNumber()).isPresent()) {
            throw new DuplicateProblemException(problem.getNumber());
        }
        repository.save(problem);
        return problem;
    }

    public Problem updateProblem(Problem problem) {
        requireExists(problem.getNumber());
        repository.save(problem);
        return problem;
    }

    public void deleteProblem(int number) {
        requireExists(number);
        repository.delete(number);
    }

    public Optional<Problem> findByNumber(int number) {
        return repository.findByNumber(number);
    }

    public List<Problem> findAll() {
        return repository.findAll();
    }

    public List<Problem> searchByTitle(String titleSubstring) {
        String needle = titleSubstring.toLowerCase();
        return repository.findAll().stream()
                .filter(p -> p.getTitle().toLowerCase().contains(needle))
                .collect(Collectors.toList());
    }

    public List<Problem> filterByDifficulty(Difficulty difficulty) {
        return repository.findAll().stream()
                .filter(p -> p.getDifficulty() == difficulty)
                .collect(Collectors.toList());
    }

    public List<Problem> filterByTopic(Topic topic) {
        return repository.findAll().stream()
                .filter(p -> p.getTopics().contains(topic))
                .collect(Collectors.toList());
    }

    public List<Problem> filterByOptimalPending(boolean optimalPending) {
        return repository.findAll().stream()
                .filter(p -> p.isOptimalPending() == optimalPending)
                .collect(Collectors.toList());
    }

    public List<Problem> filterByNeedsReview(boolean needsReview) {
        return repository.findAll().stream()
                .filter(p -> p.isNeedsReview() == needsReview)
                .collect(Collectors.toList());
    }

    public Problem markOptimalDone(int number) {
        Problem problem = repository.findByNumber(number)
                .orElseThrow(() -> new ProblemNotFoundException(number));
        problem.setOptimalPending(false);
        repository.save(problem);
        return problem;
    }

    private void requireExists(int number) {
        if (repository.findByNumber(number).isEmpty()) {
            throw new ProblemNotFoundException(number);
        }
    }

    /**
     * Builds one Statistics snapshot from the current data. Deliberately
     * recomputed from scratch on every call rather than kept as running
     * counters updated on each add/delete — for a personal tracker's data
     * volume, recomputing is cheap and it's impossible for these numbers to
     * silently drift out of sync with the actual data (a classic bug class
     * with incrementally-maintained counters: forget to decrement on one
     * code path, and the count quietly lies forever).
     */
    public Statistics getStatistics() {
        List<Problem> all = repository.findAll();

        Map<Difficulty, Long> byDifficulty = new EnumMap<>(Difficulty.class);
        for (Difficulty d : Difficulty.values()) {
            byDifficulty.put(d, all.stream().filter(p -> p.getDifficulty() == d).count());
        }

        // Topic stopped being an enum (it's user-editable data now -- see
        // Topic.java), so there's no more Topic.values() to loop over here,
        // and no EnumMap either (EnumMap only works for enum keys). Instead
        // we build the count from whatever topics actually appear on at
        // least one problem: a plain HashMap keyed by Topic, whose
        // equals/hashCode (by name, case-insensitive) make it work as a map
        // key exactly like an enum constant would have.
        // One consequence worth knowing: a topic with zero problems tagged
        // on it won't show up in this map at all (there's nothing here to
        // tell us it exists). That's fine for a quick stats view -- the
        // Topics menu is still the place to see the full topic list,
        // including brand-new ones nothing has been tagged with yet.
        Map<Topic, Long> byTopic = new LinkedHashMap<>();
        for (Problem p : all) {
            for (Topic t : p.getTopics()) {
                byTopic.merge(t, 1L, Long::sum);
            }
        }

        long optimalPendingCount = all.stream().filter(Problem::isOptimalPending).count();
        long needsReviewCount = all.stream().filter(Problem::isNeedsReview).count();

        int[] streaks = computeStreaks(all);

        return new Statistics(
                all.size(),
                byDifficulty,
                byTopic,
                optimalPendingCount,
                needsReviewCount,
                streaks[0],
                streaks[1]
        );
    }

    /**
     * Streak = consecutive CALENDAR DAYS with at least one problem solved,
     * based purely on each Problem's dateSolved — not on when you happened
     * to log it. If you solve something on a Tuesday but only type it into
     * the app on Wednesday, set dateSolved to Tuesday and the streak stays
     * correct; the whole computation trusts dateSolved, not "now."
     *
     * Multiple problems on the same day count as ONE day for the streak
     * (hence collecting into a Set first) — solving five problems today
     * shouldn't count as a 5-day streak.
     *
     * "Current streak" counts backward from the most recent dateSolved,
     * but only if that date is today or yesterday. If the most recent
     * solve was two or more days ago, the streak is broken and current
     * is 0, even though "longest streak" still remembers the best run you
     * ever had.
     */
    private int[] computeStreaks(List<Problem> problems) {
        List<LocalDate> sortedDistinctDates = problems.stream()
                .map(Problem::getDateSolved)
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        if (sortedDistinctDates.isEmpty()) {
            return new int[] {0, 0};
        }

        int longest = 1;
        int run = 1;
        for (int i = 1; i < sortedDistinctDates.size(); i++) {
            if (sortedDistinctDates.get(i).equals(sortedDistinctDates.get(i - 1).plusDays(1))) {
                run++;
            } else {
                longest = Math.max(longest, run);
                run = 1;
            }
        }
        longest = Math.max(longest, run);

        LocalDate mostRecent = sortedDistinctDates.get(sortedDistinctDates.size() - 1);
        LocalDate today = LocalDate.now();

        int current;
        if (mostRecent.isBefore(today.minusDays(1))) {
            current = 0;
        } else {
            current = 1;
            for (int i = sortedDistinctDates.size() - 1; i > 0; i--) {
                if (sortedDistinctDates.get(i).equals(sortedDistinctDates.get(i - 1).plusDays(1))) {
                    current++;
                } else {
                    break;
                }
            }
        }

        return new int[] {current, longest};
    }
}
