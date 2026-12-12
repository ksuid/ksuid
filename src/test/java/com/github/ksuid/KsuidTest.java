package com.github.ksuid;

import nl.jqno.equalsverifier.EqualsVerifier;
import org.apache.commons.lang3.SerializationUtils;
import org.junit.Test;
import org.junit.experimental.theories.DataPoints;
import org.junit.experimental.theories.Theories;
import org.junit.experimental.theories.Theory;
import org.junit.runner.RunWith;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

import static java.util.stream.Collectors.joining;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

@RunWith(Theories.class)
public class KsuidTest {
    private static final String PAYLOAD_RAW = "B5A1CD34B5F99D1154FB6853345C9735";
    private static final byte[] PAYLOAD_BYTES = Hex.hexDecode(PAYLOAD_RAW);
    private static final String KSUID_RAW = "0669F7EF" + PAYLOAD_RAW;
    private static final byte[] KSUID_BYTES = Hex.hexDecode(KSUID_RAW);
    private static final String KSUID_STRING = "0ujtsYcgvSTl8PAuAdqWYSMnLOv";
    private static final int TIMESTAMP = 107608047;
    private static final int EPOCH = 1400000000;
    private static final Instant INSTANT = Instant.ofEpochSecond((long) TIMESTAMP + EPOCH);
    private static final String TIME = String.format("%1$tF %1$tT %1$tz %1$tZ", INSTANT.atZone(ZoneId.systemDefault()));
    private static final String TIME_UTC = String.format("%1$tF %1$tT %1$tz %1$tZ", INSTANT.atZone(ZoneId.of("UTC")));


    @DataPoints
    public static final int[] INCORRECT_SIZES = {0, 10, 25}; // anything but 16

    @DataPoints
    public static final Ksuid[] KSUIDS = {
            Ksuid.newBuilder().withKsuidBytes(KSUID_BYTES).build(),
            Ksuid.newBuilder().withKsuidString(KSUID_STRING).build(),
            Ksuid.newBuilder().withTimestamp(TIMESTAMP).withPayload(PAYLOAD_BYTES).build()
    };

    @Theory
    public void asBytes(final Ksuid ksuid) {
        assertThat(ksuid.asBytes()).isEqualTo(KSUID_BYTES);
    }

    @Theory
    @SuppressWarnings("deprecation")
    public void asString(final Ksuid ksuid) {
        assertThat(ksuid.asString()).isEqualTo(KSUID_STRING);
    }
    
    @Theory
    public void toString(final Ksuid ksuid) {
        assertThat(ksuid.toString()).isEqualTo(KSUID_STRING);
    }

    @Theory
    public void fromString(final Ksuid ksuid) {
        final String ksuidString = ksuid.toString();
        assertThat(Ksuid.fromString(ksuidString)).isEqualTo(ksuid);
    }
    
    @Test
    public void fromStringNilAndMax() {
        assertThat(Ksuid.fromString("000000000000000000000000000").asBytes()).isEqualTo(new byte[20]);

        final byte[] max = new byte[20];
        Arrays.fill(max, (byte) 0xFF);
        assertThat(Ksuid.fromString("aWgEPTl1tmebfsQzFP4bxwgy80V").asBytes()).isEqualTo(max);
    }

    @Test
    public void fromStringRoundTripsAnyLeadingByte() {
        for (final int first : new int[] {0x00, 0x01, 0x7F, 0x80, 0xFF}) {
            final byte[] bytes = Hex.hexDecode(KSUID_RAW);
            bytes[0] = (byte) first;
            final Ksuid ksuid = Ksuid.newBuilder().withKsuidBytes(bytes).build();
            assertThat(Ksuid.fromString(ksuid.toString())).isEqualTo(ksuid);
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void fromStringAboveMax() {
        Ksuid.fromString("aWgEPTl1tmebfsQzFP4bxwgy80W");
    }

    @Test
    public void ksuidBytesAreCopied() {
        final byte[] bytes = Hex.hexDecode(KSUID_RAW);
        final Ksuid ksuid = Ksuid.newBuilder().withKsuidBytes(bytes).build();
        Arrays.fill(bytes, (byte) 0);

        assertThat(ksuid.toString()).isEqualTo(KSUID_STRING);
        assertThat(ksuid.asRaw()).isEqualTo(KSUID_RAW);
        assertThat(ksuid).isEqualTo(KSUIDS[2]).hasSameHashCodeAs(KSUIDS[2]);
    }

    @Test
    public void payloadIsCopied() {
        final byte[] payload = Hex.hexDecode(PAYLOAD_RAW);
        final Ksuid ksuid = Ksuid.newBuilder().withTimestamp(TIMESTAMP).withPayload(payload).build();
        Arrays.fill(payload, (byte) 0);

        assertThat(ksuid.getPayload()).isEqualTo(PAYLOAD_RAW);
        assertThat(ksuid).isEqualTo(KSUIDS[0]).hasSameHashCodeAs(KSUIDS[0]);
        assertThat(ksuid.compareTo(KSUIDS[0])).isZero();
    }

    @Theory
    public void fromInstant(final Ksuid ksuid) {
        final Instant instant = ksuid.getInstant();
        final Ksuid ksuidCopy = Ksuid.fromInstant(instant);
        assertThat(ksuidCopy.getInstant()).isEqualTo(instant);
        assertThat(ksuidCopy.getPayload()).isNotEqualTo(ksuid.getPayload());
    }

    @Test
    public void fromInstantNewTimestamp() {
        final Instant instant = Instant.now();
        final Ksuid ksuid = Ksuid.fromInstant(instant);
        final Instant instantCopy = ksuid.getInstant();
        assertThat(instant.truncatedTo(ChronoUnit.SECONDS)).isEqualTo(instantCopy);
    }
    
    @Test
    public void testNewKsuid() {
        assertThat(Ksuid.newKsuid()).isNotNull();
    }

    @Theory
    public void asRaw(final Ksuid ksuid) {
        assertThat(ksuid.asRaw()).isEqualTo(KSUID_RAW);
    }

    @Theory
    public void getInstant(final Ksuid ksuid) {
        assertThat(ksuid.getInstant()).isEqualTo(Instant.ofEpochSecond(TIMESTAMP + EPOCH));
    }

    @Theory
    public void getTime(final Ksuid ksuid) {
        assertThat(ksuid.getTime()).isEqualTo(TIME);
    }

    @Theory
    public void getTimeInZone(final Ksuid ksuid) {
        assertThat(ksuid.getTime(ZoneId.of("UTC"))).isEqualTo(TIME_UTC);
    }

    @Test
    public void timeAndInspectUseAsciiDigitsInAnyLocale() {
        final Locale defaultLocale = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG"));
            final Ksuid ksuid = Ksuid.fromString(KSUID_STRING);
            assertThat(ksuid.getTime(ZoneId.of("UTC"))).isEqualTo("2017-10-10 04:00:47 +0000 UTC");
            assertThat(ksuid.toInspectString()).contains("Timestamp: " + TIMESTAMP);
        } finally {
            Locale.setDefault(defaultLocale);
        }
    }

    @Theory
    public void getTimestamp(final Ksuid ksuid) {
        assertThat(ksuid.getTimestamp()).isEqualTo(TIMESTAMP);
    }

    @Theory
    public void getPayload(final Ksuid ksuid) {
        assertThat(ksuid.getPayload()).isEqualTo(PAYLOAD_RAW);
    }

    @Theory
    public void toInspectString(final Ksuid ksuid) {
        final String s = String.format("REPRESENTATION:%n%n  String: %1$s%n     Raw: %2$s%n%nCOMPONENTS:%n%n       Time: %3$s%n  Timestamp: %4$d%n    Payload: %5$s%n",
                                       KSUID_STRING, KSUID_RAW, TIME, TIMESTAMP, PAYLOAD_RAW);
        assertThat(ksuid.toInspectString()).isEqualTo(s);
    }

    @Theory
    public void testToLogString(final Ksuid ksuid) {
        assertThat(ksuid.toLogString()).isEqualTo("Ksuid[string = 0ujtsYcgvSTl8PAuAdqWYSMnLOv"  +
                                                       ", timestamp = " + TIMESTAMP +
                                                       ", payload = [-75, -95, -51, 52, -75, -7, -99, 17, 84, -5, 104, 83, 52, 92, -105, 53]" +
                                                       ", ksuidBytes = [6, 105, -9, -17, -75, -95, -51, 52, -75, -7, -99, 17, 84, -5, 104, 83, 52, 92, -105, 53]]");
    }

    @Test
    public void equalsAndHashcode() {
        EqualsVerifier.forClass(Ksuid.class).verify();
        assertThat(KSUIDS[0]).isEqualTo(KSUIDS[1]);
        assertThat(KSUIDS[1]).isEqualTo(KSUIDS[2]);
    }

    @Test
    public void comparableIsConsistentWithEquals() {
        assertThat(KSUIDS[0].compareTo(KSUIDS[1])).isEqualTo(0);
        assertThat(KSUIDS[1].compareTo(KSUIDS[2])).isEqualTo(0);
    }

    @Test
    public void comparable() {
        final Clock utc = Clock.systemUTC();

        final KsuidGenerator generator = new KsuidGenerator(new SecureRandom());
        final Ksuid first = generator.newKsuid(Instant.now(Clock.offset(utc, Duration.ofSeconds(2))));
        final Ksuid second = generator.newKsuid(Instant.now(Clock.offset(utc, Duration.ofSeconds(4))));
        final Ksuid third = generator.newKsuid(Instant.now(Clock.offset(utc, Duration.ofSeconds(6))));
        final Ksuid fourth = generator.newKsuid(Instant.now(Clock.offset(utc, Duration.ofSeconds(8))));

        final List<Ksuid> orderedList = Arrays.asList(first, second, third, fourth);
        final List<Ksuid> list = Arrays.asList(first, second, third, fourth);
        while (list.equals(orderedList)) {
            Collections.shuffle(list);
        }
        Collections.sort(list);
        assertThat(list).isEqualTo(orderedList);
    }

    @Test
    public void timestampIsUnsigned() {
        // Max KSUID: timestamp 0xFFFFFFFF is 2150-06-19T23:21:35Z, the same as segmentio/ksuid.
        final Ksuid max = Ksuid.fromString("aWgEPTl1tmebfsQzFP4bxwgy80V");
        assertThat(max.getInstant()).isEqualTo(Instant.parse("2150-06-19T23:21:35Z"));
        assertThat(max.toInspectString()).contains("Timestamp: 4294967295");
        assertThat(max.toLogString()).contains("timestamp = 4294967295");

        // A KSUID made after 2082-05-31T20:07:28Z has the top timestamp bit set.
        final Instant late = Instant.parse("2100-01-01T00:00:00Z");
        final Ksuid lateKsuid = new KsuidGenerator(new SecureRandom()).newKsuid(late);
        assertThat(lateKsuid.getInstant()).isEqualTo(late);
    }

    @Test
    public void comparableWithTopTimestampBitSet() {
        final Ksuid nil = Ksuid.fromString("000000000000000000000000000");
        final Ksuid max = Ksuid.fromString("aWgEPTl1tmebfsQzFP4bxwgy80V");
        final KsuidGenerator generator = new KsuidGenerator(new SecureRandom());
        final Ksuid before = generator.newKsuid(Instant.parse("2082-01-01T00:00:00Z"));
        final Ksuid after = generator.newKsuid(Instant.parse("2083-01-01T00:00:00Z"));

        assertThat(nil.compareTo(max)).isNegative();
        assertThat(max.compareTo(nil)).isPositive();
        assertThat(before.compareTo(after)).isNegative();

        final List<Ksuid> list = Arrays.asList(max, after, nil, before);
        Collections.sort(list);
        assertThat(list).containsExactly(nil, before, after, max);
    }

    @Theory
    public void constructWithIncorrectPayloadSize(final int incorrectSize) {
        assertThatCode(() -> Ksuid.newBuilder().withTimestamp(TIMESTAMP).withPayload(new byte[incorrectSize]).build())
                .hasStackTraceContaining("payload is not expected length of 16 bytes");
    }

    @Theory
    public void constructWithIncorrectKsuidBytesSize(final int incorrectSize) {
        assertThatCode(() -> Ksuid.newBuilder().withKsuidBytes(new byte[incorrectSize]).build())
                .hasStackTraceContaining("ksuid is not expected length of 20 bytes");
    }

    @Theory
    public void constructWithIncorrectKsuidStringSize(final int incorrectSize) {
        assertThatCode(() -> {
            Ksuid.newBuilder()
                 .withKsuidString(IntStream.range(0, incorrectSize).mapToObj(i -> "a").collect(joining()))
                 .build();
        }).hasStackTraceContaining("ksuid string is not expected length of 27 characters");
    }
    
    @Test
    public void testSerialization() {
        final Ksuid ksuid = Ksuid.newKsuid();
        final Ksuid copy = SerializationUtils.roundtrip(ksuid);
        assertThat(copy).isEqualTo(ksuid);
    }
}
