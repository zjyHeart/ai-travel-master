package com.yupi.aitravel.memory;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;
import org.objenesis.strategy.StdInstantiatorStrategy;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** 仅用于本地演示的会话记忆持久化；生产环境可替换为 Redis 或数据库。 */
public class PersistentFileChatMemory implements ChatMemory {

    private static final Kryo KRYO = new Kryo();
    private final Path baseDirectory;

    static {
        KRYO.setRegistrationRequired(false);
        KRYO.setInstantiatorStrategy(new StdInstantiatorStrategy());
    }

    public PersistentFileChatMemory(Path baseDirectory) {
        this.baseDirectory = baseDirectory.toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.baseDirectory);
        } catch (IOException exception) {
            throw new IllegalStateException("无法创建会话记忆目录", exception);
        }
    }

    @Override
    public synchronized void add(String conversationId, List<Message> messages) {
        List<Message> allMessages = get(conversationId);
        allMessages.addAll(messages);
        try (Output output = new Output(Files.newOutputStream(fileFor(conversationId)))) {
            KRYO.writeObject(output, new ArrayList<>(allMessages));
        } catch (IOException exception) {
            throw new IllegalStateException("保存会话记忆失败", exception);
        }
    }

    @Override
    public synchronized List<Message> get(String conversationId) {
        Path target = fileFor(conversationId);
        if (!Files.isRegularFile(target)) {
            return new ArrayList<>();
        }
        try (Input input = new Input(Files.newInputStream(target))) {
            return new ArrayList<>(KRYO.readObject(input, ArrayList.class));
        } catch (IOException exception) {
            throw new IllegalStateException("读取会话记忆失败", exception);
        }
    }

    @Override
    public synchronized void clear(String conversationId) {
        try {
            Files.deleteIfExists(fileFor(conversationId));
        } catch (IOException exception) {
            throw new IllegalStateException("清除会话记忆失败", exception);
        }
    }

    private Path fileFor(String conversationId) {
        if (conversationId == null || !conversationId.matches("[a-zA-Z0-9_-]{1,80}")) {
            throw new IllegalArgumentException("会话标识格式不合法");
        }
        Path target = baseDirectory.resolve(conversationId + ".kryo").normalize();
        if (!target.startsWith(baseDirectory)) {
            throw new IllegalArgumentException("会话标识越界");
        }
        return target;
    }
}
