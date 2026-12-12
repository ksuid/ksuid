package com.github.ksuid;

import java.io.Serializable;
import java.nio.ByteBuffer;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Locale;
import java.util.Objects;
import java.util.StringJoiner;

import static com.github.ksuid.Base62.base62Decode;
import static com.github.ksuid.Base62.base62Encode;
import static com.github.ksuid.Hex.hexEncode;

/**
 * A K-Sortable Globally Unique ID (KSUID).
 * <p>
 * Using {@link KsuidGenerator} is the recommended way to create Ksuid objects.
 * <p>
 * See <a href="https://github.com/segmentio/ksuid">https://github.com/segmentio/ksuid</a>.
 */
public class Ksuid implements Comparable<Ksuid>, Serializable {
    static final int EPOCH = 1400000000;
    public static final int PAYLOAD_BYTES = 16;

    private static final int TIMESTAMP_BYTES = 4;
    private static final int TOTAL_BYTES = TIMESTAMP_BYTES + PAYLOAD_BYTES;
    private static final int PAD_TO_LENGTH = 27;
    private static final Comparator<Ksuid> COMPARATOR = Comparator.<Ksuid>comparingLong(k -> Integer.toUnsignedLong(k.timestamp))
                                                                  .thenComparing(Ksuid::getPayload);

    private static final long serialVersionUID = 3069563682618421304L;

    private final int timestamp;
    private final byte[] payload;
    private final byte[] ksuidBytes;

    private Ksuid(final Builder builder) {
        if (builder.ksuidBytes != null) {
            if (builder.ksuidBytes.length != TOTAL_BYTES) {
                throw new IllegalArgumentException("ksuid is not expected length of " + TOTAL_BYTES + " bytes");
            }

            ksuidBytes = Arrays.copyOf(builder.ksuidBytes, TOTAL_BYTES);
            final ByteBuffer byteBuffer = ByteBuffer.wrap(ksuidBytes);
            timestamp = byteBuffer.getInt();
            payload = new byte[PAYLOAD_BYTES];
            byteBuffer.get(payload);
        } else {
            if (builder.payload.length != PAYLOAD_BYTES) {
                throw new IllegalArgumentException("payload is not expected length of " + PAYLOAD_BYTES + " bytes");
            }

            timestamp = builder.timestamp;
            payload = Arrays.copyOf(builder.payload, PAYLOAD_BYTES);
            ksuidBytes = ByteBuffer.allocate(TOTAL_BYTES)
                                   .putInt(timestamp)
                                   .put(payload)
                                   .array();
        }
    }

    /**
     * A builder to create a {@link Ksuid}.
     *
     * @return builder
     */
    public static Builder newBuilder() {
        return new Builder();
    }

    /**
     * Static factory to retrieve a new Ksuid.
     *
     * The {@code Ksuid} is generated using a cryptographically strong pseudo
     * random number generator.
     *
     * @return  A randomly generated {@code Ksuid}
     */
    public static Ksuid newKsuid() {
        return KsuidGenerator.createKsuid();
    }
    
    /**
     * Creates a {@code Ksuid} from the string standard representation as
     * described in the {@link #toString} method.
     * 
     * @param  ksuidString
     *         A string that specifies a {@code Ksuid}
     *
     * @return  A {@code Ksuid} with the specified value
     */
    public static Ksuid fromString(final String ksuidString) {
        return new Builder()
                .withKsuidString(ksuidString)
                .build();
    }

    /**
     * Creates a {@code Ksuid} with a timestamp component derived from the given Innstant
     * and random bytes provided by a cryptographically strong pseudo random number generator.
     * <p>
     * The instant must fall within the range of the unsigned 32-bit KSUID timestamp,
     * from 2014-05-13T16:53:20Z through 2150-06-19T23:21:35Z (inclusive).
     *
     * @param  instant
     *         timestamp for Ksuid
     *
     * @return  A {@code Ksuid} with the specified value
     * @throws IllegalArgumentException if the instant is outside the KSUID timestamp range
     */
    public static Ksuid fromInstant(final Instant instant) {
        return KsuidGenerator.getInstance()
                .newKsuid(instant);
    }

    /**
     * Get the KSUID as a byte array.
     *
     * @return KSUID bytes
     */
    public byte[] asBytes() {
        return Arrays.copyOf(ksuidBytes, ksuidBytes.length);
    }

    /**
     * Returns a {@code String} object representing this {@code Ksuid}. <code>0ujtsYcgvSTl8PAuAdqWYSMnLOv</code>
     *
     * @return  A string representation of this {@code Ksuid}
     * @deprecated Use {@link #toString()}. Retained for backward-compatibility
     */
    @Deprecated
    public String asString() {
        return toString();
    }

    /**
     * Get the KSUID as a hex string. e.g. <code>0669F7EFB5A1CD34B5F99D1154FB6853345C9735</code>
     *
     * @return KSUID hex string
     */
    public String asRaw() {
        return hexEncode(ksuidBytes);
    }

    /**
     * Get the KSUID time component as an Instant.
     *
     * @return an Instant
     */
    public Instant getInstant() {
        return Instant.ofEpochSecond(Integer.toUnsignedLong(timestamp) + EPOCH);
    }

    /**
     * Get the KSUID time component in the system default timezone. e.g. <code>2017-10-09 21:00:47 -0700 PDT</code>
     *
     * @return KSUID time component string
     */
    public String getTime() {
        return getTime(ZoneId.systemDefault());
    }

    /**
     * Get the KSUID time component in the provided timezone. e.g. <code>2017-10-10 04:00:47 +0000 UTC</code>
     *
     * @param zoneId the timezone
     * @return KSUID time component string
     */
    public String getTime(final ZoneId zoneId) {
        return String.format(Locale.ROOT, "%1$tF %1$tT %1$tz %1$tZ", getInstant().atZone(zoneId));
    }

    /**
     * Get the KSUID timestamp component.
     * <p>
     * The timestamp is an unsigned 32-bit value. Values above {@link Integer#MAX_VALUE}
     * come back as negative ints; use {@link Integer#toUnsignedLong(int)} to read them.
     *
     * @return KSUID timestamp component
     */
    public int getTimestamp() {
        return timestamp;
    }

    /**
     * Get the KSUID payload component. e.g. <code>B5A1CD34B5F99D1154FB6853345C9735</code>
     *
     * @return KSUID payload component
     */
    public String getPayload() {
        return hexEncode(payload);
    }

    /**
     * Get the KSUID inspect formatting string representation. e.g.
     * <pre>
     *  REPRESENTATION:
     *  
     *    String: 0ujtsYcgvSTl8PAuAdqWYSMnLOv
     *       Raw: 0669F7EFB5A1CD34B5F99D1154FB6853345C9735
     *  
     *  COMPONENTS:
     *  
     *         Time: 2017-10-09 21:00:47 -0700 PDT
     *    Timestamp: 107608047
     *      Payload: B5A1CD34B5F99D1154FB6853345C9735
     * </pre>
     *
     * @return KSUID inspect formatting string
     */
    public String toInspectString() {
        return String.format(Locale.ROOT, "REPRESENTATION:%n%n  String: %1$s%n     Raw: %2$s%n%nCOMPONENTS:%n%n       Time: %3$s%n  Timestamp: %4$d%n    Payload: %5$s%n",
                             toString(), asRaw(), getTime(), Integer.toUnsignedLong(timestamp), getPayload());
    }

    /**
     * Get string representation suitable for logging. e.g.
     * <pre>
     * Ksuid[asString = 0ujtsYcgvSTl8PAuAdqWYSMnLOv, timestamp = 107608047, payload = [-75, ...], ksuidBytes = [6, ...]]
     * </pre>
     * 
     * @return KSUID log string
     * @see #toString()
     */
    public String toLogString() {
        return new StringJoiner(", ", this.getClass().getSimpleName() + "[", "]")
                .add("string = " + toString())
                .add("timestamp = " + Integer.toUnsignedLong(timestamp))
                .add("payload = " + Arrays.toString(payload))
                .add("ksuidBytes = " + Arrays.toString(ksuidBytes))
                .toString();
    }

    @Override
    public final boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Ksuid)) {
            return false;
        }

        final Ksuid that = (Ksuid) o;

        return Objects.equals(this.timestamp, that.timestamp) &&
                Arrays.equals(this.payload, that.payload) &&
                Arrays.equals(this.ksuidBytes, that.ksuidBytes);
    }

    @Override
    public final int hashCode() {
        int result = Objects.hash(timestamp);
        result = 31 * result + Arrays.hashCode(payload);
        result = 31 * result + Arrays.hashCode(ksuidBytes);
        return result;
    }

    /**
     * Returns a {@code String} object representing this {@code Ksuid}. <code>0ujtsYcgvSTl8PAuAdqWYSMnLOv</code>
     *
     * @return  A string representation of this {@code Ksuid}
     */
    @Override
    public String toString() {
        return base62Encode(ksuidBytes, PAD_TO_LENGTH);
    }

    @Override
    public int compareTo(final Ksuid other) {
        Objects.requireNonNull(other, "other ksuid must not be null");
        return COMPARATOR.compare(this, other);
    }


    /**
     * Builder to create a {@link Ksuid}.
     * <p>
     * Get a Builder using {@link Ksuid#newBuilder() Ksuid.newBuilder()}.
     */
    public static final class Builder {
        private int timestamp;
        private byte[] payload;
        private byte[] ksuidBytes;

        private Builder() {
        }

        /**
         * Specify the timestamp component of a KSUID.
         * <p>
         * The payload must also be specified before {@link #build()} is called.
         *
         * @param timestamp the timestamp component
         * @return this builder
         */
        public Builder withTimestamp(final int timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        /**
         * Specify the payload component of a KSUID.
         * <p>
         * The timestamp must also be specified before {@link #build()} is called.
         *
         * @param payload the payload component
         * @return this builder
         */
        public Builder withPayload(final byte[] payload) {
            this.payload = payload;
            return this;
        }

        /**
         * Specify the KSUID bytes of the form returned by {@link #asBytes()}.
         * <p>
         * The values for payload and timestamp will be ignored when {@link #build()} is called.
         *
         * @param ksuidBytes the KSUID bytes
         * @return this builder
         */
        public Builder withKsuidBytes(final byte[] ksuidBytes) {
            this.ksuidBytes = ksuidBytes;
            return this;
        }

        /**
         * Specify the KSUID string of the form returned by {@link #asString()}.
         * <p>
         * The values for payload and timestamp will be ignored when {@link #build()} is called.
         *
         * @param ksuidString the KSUID string
         * @return this builder
         * @throws IllegalArgumentException if the string is not 27 characters long, has a
         *         character outside the Base62 alphabet, or is above the largest KSUID
         *         ({@code aWgEPTl1tmebfsQzFP4bxwgy80V})
         */
        public Builder withKsuidString(final String ksuidString) {
            if (ksuidString.length() != PAD_TO_LENGTH) {
                throw new IllegalArgumentException("ksuid string is not expected length of " + PAD_TO_LENGTH + " characters");
            }
            this.ksuidBytes = base62Decode(ksuidString, TOTAL_BYTES);
            return this;
        }

        /**
         * Build a {@link Ksuid} instance.
         * <p>
         * You must have specified either KSUID bytes, KSUID string, or a timestamp and payload.
         *
         * @return a new {@link Ksuid} instance
         */
        public Ksuid build() {
            return new Ksuid(this);
        }
    }

}
