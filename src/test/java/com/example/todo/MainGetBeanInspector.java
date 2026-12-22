package com.example.todo;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class MainGetBeanInspector {
    private static final Path CLASSES = Path.of("target/classes/com/example/todo");

    private MainGetBeanInspector() {
    }

    static Result inspect() throws IOException {
        Result result = new Result();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(CLASSES, "Main*.class")) {
            for (Path classFile : stream) {
                inspectClass(ClassFile.parse(Files.readAllBytes(classFile)), result);
            }
        }
        return result;
    }

    private static void inspectClass(ClassFile classFile, Result result) {
        for (byte[] code : classFile.methods) {
            inspectCode(classFile, code, result);
        }
    }

    private static void inspectCode(ClassFile classFile, byte[] code, Result result) {
        Frame frame = new Frame();
        int i = 0;
        while (i < code.length) {
            int opcode = code[i] & 0xff;
            int length = instructionLength(code, i);
            switch (opcode) {
                case 0x01 -> frame.push(null); // aconst_null
                case 0x12 -> frame.push(classLiteral(classFile, code[i + 1] & 0xff, result));
                case 0x13 -> frame.push(classLiteral(classFile, u2(code, i + 1), result));
                case 0x14 -> { // ldc2_w
                    frame.push(null);
                    frame.push(null);
                }
                case 0x19 -> frame.push(frame.local(code[i + 1] & 0xff)); // aload
                case 0x2a, 0x2b, 0x2c, 0x2d -> frame.push(frame.local(opcode - 0x2a));
                case 0x3a -> { // astore
                    frame.store(code[i + 1] & 0xff, frame.pop());
                }
                case 0x4b, 0x4c, 0x4d, 0x4e -> frame.store(opcode - 0x4b, frame.pop());
                case 0x57 -> frame.pop(); // pop
                case 0x59 -> { // dup
                    String value = frame.pop();
                    frame.push(value);
                    frame.push(value);
                }
                case 0xb6, 0xb7, 0xb8, 0xb9 -> handleInvoke(classFile, code, i, opcode, frame, result);
                case 0xbb -> { // new
                    String type = classFile.className(u2(code, i + 1));
                    if ("org/springframework/context/annotation/AnnotationConfigApplicationContext".equals(type)) {
                        result.createdAnnotationConfigContext = true;
                    }
                    if (isManualDependency(type)) {
                        result.manualConstruction.add(type.replace('/', '.'));
                    }
                    frame.push(null);
                }
                case 0xb1, 0xb0, 0xac, 0xad, 0xae, 0xaf -> frame.clear();
                default -> frame.forgetStack();
            }
            i += length;
        }
    }

    private static String classLiteral(ClassFile classFile, int index, Result result) {
        String type = classFile.classLiteral(index);
        if (type != null && isServiceInterface(type)) {
            result.serviceInterfaceLiterals.add(type.replace('/', '.'));
        }
        return type;
    }

    private static void handleInvoke(
            ClassFile classFile, byte[] code, int i, int opcode, Frame frame, Result result) {
        MemberRef ref = classFile.memberRef(u2(code, i + 1));
        boolean isStatic = opcode == 0xb8;
        List<String> args = new ArrayList<>();
        for (String slot : argumentSlots(ref.descriptor)) {
            args.add(0, frame.pop());
            if (isWide(slot)) {
                frame.pop();
            }
        }
        if (!isStatic) {
            frame.pop();
        }
        if ("getBean".equals(ref.name) && ref.descriptor.contains("Ljava/lang/Class;")) {
            result.calledGetBean = true;
            String requested = classArgument(ref.descriptor, args);
            if (requested != null) {
                result.getBeanTypes.add(requested.replace('/', '.'));
            }
        }
        if (!ref.descriptor.endsWith(")V")) {
            frame.push(null);
            if (isWide(returnType(ref.descriptor))) {
                frame.push(null);
            }
        }
    }

    private static String classArgument(String descriptor, List<String> args) {
        List<String> slots = argumentSlots(descriptor);
        for (int i = 0; i < slots.size(); i++) {
            if ("Ljava/lang/Class;".equals(slots.get(i))) {
                return args.get(i);
            }
        }
        return null;
    }

    private static List<String> argumentSlots(String descriptor) {
        List<String> slots = new ArrayList<>();
        int i = 1;
        while (descriptor.charAt(i) != ')') {
            int start = i;
            while (descriptor.charAt(i) == '[') {
                i++;
            }
            if (descriptor.charAt(i) == 'L') {
                i = descriptor.indexOf(';', i) + 1;
            } else {
                i++;
            }
            slots.add(descriptor.substring(start, i));
        }
        return slots;
    }

    private static String returnType(String descriptor) {
        return descriptor.substring(descriptor.indexOf(')') + 1);
    }

    private static boolean isWide(String type) {
        return "J".equals(type) || "D".equals(type);
    }

    private static boolean isServiceInterface(String internalName) {
        return "com/example/todo/service/UserService".equals(internalName)
                || "com/example/todo/service/ToDoService".equals(internalName)
                || "com/example/todo/service/TaskService".equals(internalName);
    }

    private static boolean isManualDependency(String internalName) {
        return internalName.endsWith("ServiceImpl")
                || internalName.contains("/InMemory") && internalName.endsWith("Repository");
    }

    private static int instructionLength(byte[] code, int i) {
        int opcode = code[i] & 0xff;
        return switch (opcode) {
            case 0x10, 0x12, 0x15, 0x16, 0x17, 0x18, 0x19, 0x36, 0x37, 0x38, 0x39, 0x3a, 0xa9, 0xbc -> 2;
            case 0x11, 0x13, 0x14, 0x84, 0xb2, 0xb3, 0xb4, 0xb5, 0xb6, 0xb7, 0xb8, 0xbb, 0xbd, 0xc0, 0xc1, 0xc6, 0xc7 -> 3;
            case 0xc5 -> 4;
            case 0xb9, 0xba, 0xc8, 0xc9 -> 5;
            case 0xc4 -> (code[i + 1] & 0xff) == 0x84 ? 6 : 4;
            case 0xaa -> tableswitchLength(code, i);
            case 0xab -> lookupswitchLength(code, i);
            default -> opcode >= 0x99 && opcode <= 0xa8 ? 3 : 1;
        };
    }

    private static int tableswitchLength(byte[] code, int i) {
        int pad = (4 - ((i + 1) % 4)) % 4;
        int base = i + 1 + pad;
        int low = readInt(code, base + 4);
        int high = readInt(code, base + 8);
        return (base + 12 + (high - low + 1) * 4) - i;
    }

    private static int lookupswitchLength(byte[] code, int i) {
        int pad = (4 - ((i + 1) % 4)) % 4;
        int base = i + 1 + pad;
        int npairs = readInt(code, base + 4);
        return (base + 8 + npairs * 8) - i;
    }

    private static int u2(byte[] code, int i) {
        return ((code[i] & 0xff) << 8) | (code[i + 1] & 0xff);
    }

    private static int readInt(byte[] code, int i) {
        return (code[i] << 24) | ((code[i + 1] & 0xff) << 16) | ((code[i + 2] & 0xff) << 8) | (code[i + 3] & 0xff);
    }

    static final class Result {
        boolean createdAnnotationConfigContext;
        boolean calledGetBean;
        final Set<String> getBeanTypes = new HashSet<>();
        final Set<String> serviceInterfaceLiterals = new HashSet<>();
        final Set<String> manualConstruction = new HashSet<>();
    }

    private static final class Frame {
        private final List<String> stack = new ArrayList<>();
        private final List<String> locals = new ArrayList<>();

        void push(String value) {
            stack.add(value);
        }

        String pop() {
            return stack.isEmpty() ? null : stack.remove(stack.size() - 1);
        }

        String local(int index) {
            return index < locals.size() ? locals.get(index) : null;
        }

        void store(int index, String value) {
            while (locals.size() <= index) {
                locals.add(null);
            }
            locals.set(index, value);
        }

        void clear() {
            stack.clear();
        }

        void forgetStack() {
            for (int i = 0; i < stack.size(); i++) {
                stack.set(i, null);
            }
        }
    }

    private record MemberRef(String name, String descriptor) {
    }

    private static final class ClassFile {
        private final String[] utf8;
        private final Integer[] classNames;
        private final int[] refNameAndType;
        private final int[] nameAndTypeName;
        private final int[] nameAndTypeDescriptor;
        private final List<byte[]> methods = new ArrayList<>();
        private final byte[] bytes;
        private int offset;

        private ClassFile(byte[] bytes, int constantCount) {
            this.bytes = bytes;
            this.utf8 = new String[constantCount];
            this.classNames = new Integer[constantCount];
            this.refNameAndType = new int[constantCount];
            this.nameAndTypeName = new int[constantCount];
            this.nameAndTypeDescriptor = new int[constantCount];
        }

        static ClassFile parse(byte[] bytes) {
            int count = ((bytes[8] & 0xff) << 8) | (bytes[9] & 0xff);
            ClassFile classFile = new ClassFile(bytes, count);
            classFile.offset = 10;
            classFile.readConstantPool(count);
            classFile.offset += 6;
            int interfaces = classFile.readU2();
            classFile.offset += interfaces * 2;
            classFile.skipMembers();
            classFile.readMethods();
            return classFile;
        }

        private void readConstantPool(int count) {
            for (int i = 1; i < count; i++) {
                int tag = bytes[offset++] & 0xff;
                switch (tag) {
                    case 1 -> {
                        int length = readU2();
                        utf8[i] = new String(bytes, offset, length);
                        offset += length;
                    }
                    case 7 -> classNames[i] = readU2();
                    case 8, 16, 19, 20 -> offset += 2;
                    case 9, 10, 11 -> {
                        offset += 2;
                        refNameAndType[i] = readU2();
                    }
                    case 12 -> {
                        nameAndTypeName[i] = readU2();
                        nameAndTypeDescriptor[i] = readU2();
                    }
                    case 15 -> offset += 3;
                    case 3, 4, 17, 18 -> offset += 4;
                    case 5, 6 -> {
                        offset += 8;
                        i++;
                    }
                    default -> throw new IllegalStateException("Unsupported constant pool tag: " + tag);
                }
            }
        }

        private void skipMembers() {
            int fields = readU2();
            for (int i = 0; i < fields; i++) {
                offset += 6;
                skipAttributes();
            }
        }

        private void readMethods() {
            int count = readU2();
            for (int i = 0; i < count; i++) {
                offset += 6;
                methods.add(readCode());
            }
        }

        private byte[] readCode() {
            int attributes = readU2();
            byte[] code = null;
            for (int i = 0; i < attributes; i++) {
                int nameIndex = readU2();
                int length = readInt();
                if ("Code".equals(utf8[nameIndex])) {
                    int codeLength = readIntAt(offset + 4);
                    code = new byte[codeLength];
                    System.arraycopy(bytes, offset + 8, code, 0, codeLength);
                }
                offset += length;
            }
            return code == null ? new byte[0] : code;
        }

        private void skipAttributes() {
            int attributes = readU2();
            for (int i = 0; i < attributes; i++) {
                offset += 2;
                offset += readInt();
            }
        }

        String className(int index) {
            return utf8[classNames[index]];
        }

        String classLiteral(int index) {
            return classNames[index] == null ? null : className(index);
        }

        MemberRef memberRef(int index) {
            int nameAndType = refNameAndType[index];
            return new MemberRef(utf8[nameAndTypeName[nameAndType]], utf8[nameAndTypeDescriptor[nameAndType]]);
        }

        private int readU2() {
            int value = ((bytes[offset] & 0xff) << 8) | (bytes[offset + 1] & 0xff);
            offset += 2;
            return value;
        }

        private int readInt() {
            int value = readIntAt(offset);
            offset += 4;
            return value;
        }

        private int readIntAt(int at) {
            return ((bytes[at] & 0xff) << 24) | ((bytes[at + 1] & 0xff) << 16)
                    | ((bytes[at + 2] & 0xff) << 8) | (bytes[at + 3] & 0xff);
        }
    }
}
