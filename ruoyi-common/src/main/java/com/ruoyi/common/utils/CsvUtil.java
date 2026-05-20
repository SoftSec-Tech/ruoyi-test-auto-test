package com.ruoyi.common.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.servlet.http.HttpServletResponse;

/**
 * CSV 文件导入导出工具类
 *
 * @author ruoyi
 */
public class CsvUtil<T>
{
    /** 导出类型 */
    public enum Type
    {
        /** 导出 */
        EXPORT,
        /** 导入模板 */
        IMPORT
    }

    /**
     * 字段反射缓存，避免重复调用 getDeclaredFields
     * Key: Class, Value: Field[]
     */
    private static final ConcurrentHashMap<Class<?>, Field[]> FIELD_CACHE = new ConcurrentHashMap<>();

    private Class<T> clazz;

    private Type type = Type.EXPORT;

    public CsvUtil(Class<T> clazz)
    {
        this.clazz = clazz;
        cacheFields(clazz);
    }

    public CsvUtil(Class<T> clazz, Type type)
    {
        this.clazz = clazz;
        this.type = type;
        cacheFields(clazz);
    }

    /**
     * 缓存类的字段信息，提升反射性能
     */
    private void cacheFields(Class<?> targetClass)
    {
        if (!FIELD_CACHE.containsKey(targetClass))
        {
            Field[] fields = targetClass.getDeclaredFields();
            for (Field field : fields)
            {
                field.setAccessible(true);
            }
            FIELD_CACHE.put(targetClass, fields);
        }
    }

    /**
     * 获取缓存的字段信息
     */
    private Field[] getCachedFields()
    {
        return FIELD_CACHE.get(clazz);
    }

    /**
     * 获取字段缓存大小（用于监控）
     */
    public static int getCacheSize()
    {
        return FIELD_CACHE.size();
    }

    /**
     * 清除字段缓存
     */
    public static void clearCache()
    {
        FIELD_CACHE.clear();
    }

    /**
     * 导出 CSV 文件到 HTTP 响应
     *
     * @param response HTTP 响应对象
     * @param list 数据列表
     * @param sheetName 文件名（不含扩展名）
     */
    public void exportCsv(HttpServletResponse response, List<T> list, String sheetName)
    {
        response.setContentType("text/csv; charset=UTF-8");
        try
        {
            String fileName = URLEncoder.encode(sheetName + ".csv", StandardCharsets.UTF_8.toString());
            response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
        }
        catch (java.io.UnsupportedEncodingException e)
        {
            response.setHeader("Content-Disposition", "attachment; filename=\"" + sheetName + ".csv\"");
        }

        try (OutputStream os = response.getOutputStream();
             PrintWriter writer = new PrintWriter(new OutputStreamWriter(os, StandardCharsets.UTF_8)))
        {
            writeCsv(writer, list);
            writer.flush();
        }
        catch (IOException e)
        {
            throw new RuntimeException("导出 CSV 文件失败", e);
        }
    }

    /**
     * 构建 CSV 表头行
     *
     * @param fields 字段数组
     * @return 表头数组
     */
    public String[] buildHeaders(Field[] fields)
    {
        String[] headers = new String[fields.length];
        for (int i = 0; i < fields.length; i++)
        {
            headers[i] = escapeCsvValue(fields[i].getName());
        }
        return headers;
    }

    /**
     * 写入 CSV 数据
     *
     * @param writer PrintWriter 对象
     * @param list 数据列表
     */
    public void writeCsv(PrintWriter writer, List<T> list) throws IOException
    {
        if (list == null || list.isEmpty())
        {
            return;
        }

        Field[] fields = getCachedFields();

        // 写入表头
        String[] headers = buildHeaders(fields);
        writer.println(String.join(",", headers));

        // 写入数据行
        for (T entity : list)
        {
            String[] row = buildRow(fields, entity);
            writer.println(String.join(",", row));
        }
    }

    /**
     * 构建数据行
     */
    private String[] buildRow(Field[] fields, T entity)
    {
        String[] row = new String[fields.length];
        for (int i = 0; i < fields.length; i++)
        {
            try
            {
                Object value = fields[i].get(entity);
                row[i] = escapeCsvValue(value);
            }
            catch (IllegalAccessException e)
            {
                row[i] = "";
            }
        }
        return row;
    }

    /**
     * 从 CSV 输入流导入数据
     *
     * @param inputStream CSV 输入流
     * @return 解析后的实体列表
     */
    public List<T> importCsv(InputStream inputStream)
    {
        List<T> result = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8)))
        {
            String headerLine = reader.readLine();
            if (headerLine == null)
            {
                return result;
            }

            Field[] fields = getCachedFields();
            String[] headers = parseCsvLine(headerLine);

            String line;
            while ((line = reader.readLine()) != null)
            {
                if (line.trim().isEmpty())
                {
                    continue;
                }
                String[] values = parseCsvLine(line);
                T entity = createEntity(fields, headers, values);
                if (entity != null)
                {
                    result.add(entity);
                }
            }
        }
        catch (IOException e)
        {
            throw new RuntimeException("导入 CSV 文件失败", e);
        }
        return result;
    }

    /**
     * 解析 CSV 行数据
     */
    private String[] parseCsvLine(String line)
    {
        List<String> values = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++)
        {
            char c = line.charAt(i);
            if (c == '"')
            {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"')
                {
                    sb.append('"');
                    i++;
                }
                else
                {
                    inQuotes = !inQuotes;
                }
            }
            else if (c == ',' && !inQuotes)
            {
                values.add(sb.toString());
                sb = new StringBuilder();
            }
            else
            {
                sb.append(c);
            }
        }
        values.add(sb.toString());
        return values.toArray(new String[0]);
    }

    /**
     * 根据 CSV 数据创建实体对象
     */
    private T createEntity(Field[] fields, String[] headers, String[] values)
    {
        try
        {
            Constructor<T> constructor = clazz.getDeclaredConstructor();
            constructor.setAccessible(true);
            T entity = constructor.newInstance();

            for (int i = 0; i < headers.length && i < values.length; i++)
            {
                String headerName = headers[i].trim();
                String value = values[i].trim();
                if (value.isEmpty())
                {
                    continue;
                }

                for (Field field : fields)
                {
                    if (field.getName().equalsIgnoreCase(headerName))
                    {
                        setFieldValue(field, entity, value);
                        break;
                    }
                }
            }
            return entity;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    /**
     * 设置字段值，自动类型转换
     */
    private void setFieldValue(Field field, T entity, String value) throws IllegalAccessException
    {
        Class<?> fieldType = field.getType();
        if (fieldType == String.class)
        {
            field.set(entity, value);
        }
        else if (fieldType == Long.class || fieldType == long.class)
        {
            field.set(entity, Long.parseLong(value));
        }
        else if (fieldType == Integer.class || fieldType == int.class)
        {
            field.set(entity, Integer.parseInt(value));
        }
        else if (fieldType == Double.class || fieldType == double.class)
        {
            field.set(entity, Double.parseDouble(value));
        }
        else if (fieldType == Boolean.class || fieldType == boolean.class)
        {
            field.set(entity, Boolean.parseBoolean(value));
        }
        else
        {
            field.set(entity, value);
        }
    }

    /**
     * 转义 CSV 值（处理逗号、引号、换行）
     */
    private String escapeCsvValue(Object value)
    {
        if (value == null)
        {
            return "";
        }

        String str = value.toString();
        if (str.contains(",") || str.contains("\"") || str.contains("\n") || str.contains("\r"))
        {
            str = str.replace("\"", "\"\"");
            return "\"" + str + "\"";
        }
        return str;
    }
}
