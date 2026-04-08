package com.bigleagues.stream.model;

public class StreamDataSource extends BaseDataSource {

    private PipedInputStream inputStream;
    private final PipedOutputStream outputStream;

    public StreamDataSource(PipedOutputStream outputStream) {
        super(false);
        this.outputStream = outputStream;
    }

    @Override
    public long open(DataSpec dataSpec) throws IOException {
        inputStream = new PipedInputStream(outputStream, 1024 * 1024); // 1MB buffer
        return C.LENGTH_UNSET;
    }

    @Override
    public int read(byte[] buffer, int offset, int length) throws IOException {
        if (inputStream == null) return C.RESULT_END_OF_INPUT;
        int bytesRead = inputStream.read(buffer, offset, length);
        return bytesRead == -1 ? C.RESULT_END_OF_INPUT : bytesRead;
    }

    @Override
    public Uri getUri() {
        return Uri.parse("stream://live");
    }

    @Override
    public void close() throws IOException {
        if (inputStream != null) inputStream.close();
    }
}
