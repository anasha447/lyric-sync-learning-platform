-- What people search for, as totals per day. Never who it was. The texts are deleted after 12 months,
-- because people can type anything.
CREATE TABLE statistics.searches (
    day   DATE   NOT NULL,
    text  TEXT   NOT NULL,
    times BIGINT NOT NULL CHECK (times > 0),
    PRIMARY KEY (day, text)
);
