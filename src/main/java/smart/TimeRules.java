package smart;

import java.time.*;
import java.util.*;

import static java.lang.Math.*;

public class TimeRules {
    public record Shift(LocalDate day, int start, int end, int lunch, int resume, int grace, String week, int cutoff) {
        boolean working(LocalDate date) {
            return week.contains("" + date.getDayOfWeek().getValue());
        }

        int minutes(int in, int out) {
            return max(0, out - in - overlap(in, out, lunch, resume));
        }
    }

    public record Result(String status, int minutes, boolean expected, boolean present, boolean late, boolean early,
                         int leave) {
    }

    public static int overlap(int a, int b, int c, int d) {
        return max(0, min(b, d) - max(a, c));
    }

    public static int minute(Object v) {
        return LocalTime.parse(v.toString()).toSecondOfDay() / 60;
    }

    // 使用秒数判断边界，工时按整分钟显示。已批假从应出勤区间中剔除。
    public static Result evaluate(Shift r, LocalDate d, LocalDateTime now, boolean holiday, String ti, String ot, List<int[]> leaves) {
        boolean work = r.working(d) && !holiday;
        int first = -1, last = -1, leave = 0;
        if (work) for (int m = r.start; m < r.end; m++) {
            if (m >= r.lunch && m < r.resume) continue;
            boolean off = false;
            for (var range : leaves)
                if (m >= range[0] && m < range[1]) {
                    off = true;
                    break;
                }
            if (off) leave++;
            else {
                if (first < 0) first = m;
                last = m + 1;
            }
        }
        boolean due = first >= 0, in = ti != null, out = ot != null;
        boolean finished = d.isBefore(now.toLocalDate()) || d.equals(now.toLocalDate()) && minute(now.toLocalTime()) >= r.cutoff;
        boolean late = due && in && LocalTime.parse(ti).toSecondOfDay() > (first + r.grace) * 60;
        boolean early = due && out && minute(ot) < last;
        int mins = in && out ? r.minutes(minute(ti), minute(ot)) : 0;
        List<String> labels = new ArrayList<>();
        if (!work) labels.add("休息");
        if (leave > 0) labels.add("请假");
        if (late) labels.add("迟到");
        if (early) labels.add("早退");
        if (due && !in) labels.add(finished ? "缺勤" : "待签到");
        if (in && !out) labels.add(finished ? "缺卡" : "在岗");
        if (in && out && !late && !early) labels.add(work ? "正常" : "加班");
        return new Result(String.join(" · ", labels), mins, due, due && in, late, early, leave);
    }
}
