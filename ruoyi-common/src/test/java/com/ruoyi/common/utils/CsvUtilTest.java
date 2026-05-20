package com.ruoyi.common.utils;

import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import com.ruoyi.common.core.domain.entity.SysUser;

/**
 * CSV 导出工具类测试
 *
 * @author ruoyi
 */
public class CsvUtilTest
{
    @Test
    public void testExportCsv_EmptyList()
    {
        CsvUtil<SysUser> util = new CsvUtil<>(SysUser.class);
        List<SysUser> list = new ArrayList<>();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintWriter writer = new PrintWriter(new java.io.OutputStreamWriter(baos, StandardCharsets.UTF_8));

        try
        {
            // 使用反射调用私有 writeCsv 方法进行测试
            java.lang.reflect.Method method = CsvUtil.class.getDeclaredMethod(
                "writeCsv", PrintWriter.class, List.class);
            method.setAccessible(true);
            method.invoke(util, writer, list);
            writer.flush();

            String output = baos.toString(StandardCharsets.UTF_8);
            Assert.assertTrue("Empty list should produce no output", output.isEmpty());
        }
        catch (Exception e)
        {
            Assert.fail("Should not throw exception for empty list: " + e.getMessage());
        }
    }

    @Test
    public void testExportCsv_NullList()
    {
        CsvUtil<SysUser> util = new CsvUtil<>(SysUser.class);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintWriter writer = new PrintWriter(new java.io.OutputStreamWriter(baos, StandardCharsets.UTF_8));

        try
        {
            java.lang.reflect.Method method = CsvUtil.class.getDeclaredMethod(
                "writeCsv", PrintWriter.class, List.class);
            method.setAccessible(true);
            method.invoke(util, writer, (List<SysUser>) null);
            writer.flush();

            String output = baos.toString(StandardCharsets.UTF_8);
            Assert.assertTrue("Null list should produce no output", output.isEmpty());
        }
        catch (Exception e)
        {
            Assert.fail("Should not throw exception for null list: " + e.getMessage());
        }
    }

    @Test
    public void testExportCsv_SingleRow()
    {
        CsvUtil<TestEntity> util = new CsvUtil<>(TestEntity.class);
        List<TestEntity> list = new ArrayList<>();

        TestEntity entity = new TestEntity();
        entity.setId(1L);
        entity.setName("test user");
        entity.setEmail("test@example.com");
        list.add(entity);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintWriter writer = new PrintWriter(new java.io.OutputStreamWriter(baos, StandardCharsets.UTF_8));

        try
        {
            java.lang.reflect.Method method = CsvUtil.class.getDeclaredMethod(
                "writeCsv", PrintWriter.class, List.class);
            method.setAccessible(true);
            method.invoke(util, writer, list);
            writer.flush();

            String output = baos.toString(StandardCharsets.UTF_8);
            String[] lines = output.split("\n");

            Assert.assertEquals("Should have header + 1 data row", 2, lines.length);
            Assert.assertEquals("id,name,email", lines[0].trim());
            Assert.assertEquals("1,test user,test@example.com", lines[1].trim());
        }
        catch (Exception e)
        {
            Assert.fail("Should not throw exception: " + e.getMessage());
        }
    }

    @Test
    public void testExportCsv_MultipleRows()
    {
        CsvUtil<TestEntity> util = new CsvUtil<>(TestEntity.class);
        List<TestEntity> list = new ArrayList<>();

        for (int i = 0; i < 3; i++)
        {
            TestEntity entity = new TestEntity();
            entity.setId((long) (i + 1));
            entity.setName("user" + (i + 1));
            entity.setEmail("user" + (i + 1) + "@example.com");
            list.add(entity);
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintWriter writer = new PrintWriter(new java.io.OutputStreamWriter(baos, StandardCharsets.UTF_8));

        try
        {
            java.lang.reflect.Method method = CsvUtil.class.getDeclaredMethod(
                "writeCsv", PrintWriter.class, List.class);
            method.setAccessible(true);
            method.invoke(util, writer, list);
            writer.flush();

            String output = baos.toString(StandardCharsets.UTF_8);
            String[] lines = output.trim().split("\n");

            Assert.assertEquals("Should have header + 3 data rows", 4, lines.length);
        }
        catch (Exception e)
        {
            Assert.fail("Should not throw exception: " + e.getMessage());
        }
    }

    @Test
    public void testEscapeCsvValue_WithComma()
    {
        CsvUtil<TestEntity> util = new CsvUtil<>(TestEntity.class);
        String value = "hello, world";
        String escaped = callEscapeCsvValue(util, value);
        Assert.assertEquals("\"hello, world\"", escaped);
    }

    @Test
    public void testEscapeCsvValue_WithQuote()
    {
        CsvUtil<TestEntity> util = new CsvUtil<>(TestEntity.class);
        String value = "say \"hello\"";
        String escaped = callEscapeCsvValue(util, value);
        Assert.assertEquals("\"say \"\"hello\"\"\"", escaped);
    }

    @Test
    public void testEscapeCsvValue_WithNewline()
    {
        CsvUtil<TestEntity> util = new CsvUtil<>(TestEntity.class);
        String value = "line1\nline2";
        String escaped = callEscapeCsvValue(util, value);
        Assert.assertEquals("\"line1\nline2\"", escaped);
    }

    @Test
    public void testEscapeCsvValue_Null()
    {
        CsvUtil<TestEntity> util = new CsvUtil<>(TestEntity.class);
        String escaped = callEscapeCsvValue(util, null);
        Assert.assertEquals("", escaped);
    }

    @Test
    public void testEscapeCsvValue_NormalString()
    {
        CsvUtil<TestEntity> util = new CsvUtil<>(TestEntity.class);
        String value = "normal text";
        String escaped = callEscapeCsvValue(util, value);
        Assert.assertEquals("normal text", escaped);
    }

    @Test
    public void testEscapeCsvValue_Integer()
    {
        CsvUtil<TestEntity> util = new CsvUtil<>(TestEntity.class);
        String escaped = callEscapeCsvValue(util, 42);
        Assert.assertEquals("42", escaped);
    }

    /**
     * 测试实体类，用于验证 CSV 导出功能
     */
    public static class TestEntity
    {
        private Long id;
        private String name;
        private String email;
        private Date createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public Date getCreatedAt() { return createdAt; }
        public void setCreatedAt(Date createdAt) { this.createdAt = createdAt; }
    }

    /**
     * 通过反射调用私有 escapeCsvValue 方法
     */
    private String callEscapeCsvValue(CsvUtil<?> util, Object value)
    {
        try
        {
            java.lang.reflect.Method method = CsvUtil.class.getDeclaredMethod(
                "escapeCsvValue", Object.class);
            method.setAccessible(true);
            return (String) method.invoke(util, value);
        }
        catch (Exception e)
        {
            throw new RuntimeException("Failed to call escapeCsvValue", e);
        }
    }

    @Test
    public void testFieldCache_Size()
    {
        CsvUtil.clearCache();
        Assert.assertEquals("Cache should be empty after clear", 0, CsvUtil.getCacheSize());

        CsvUtil<TestEntity> util = new CsvUtil<>(TestEntity.class);
        Assert.assertEquals("Cache should have 1 entry after creating CsvUtil", 1, CsvUtil.getCacheSize());

        CsvUtil<TestEntity> util2 = new CsvUtil<>(TestEntity.class);
        Assert.assertEquals("Cache should still have 1 entry for same class", 1, CsvUtil.getCacheSize());

        CsvUtil<SysUser> util3 = new CsvUtil<>(SysUser.class);
        Assert.assertEquals("Cache should have 2 entries for different classes", 2, CsvUtil.getCacheSize());
    }

    @Test
    public void testFieldCache_Clear()
    {
        CsvUtil<TestEntity> util = new CsvUtil<>(TestEntity.class);
        Assert.assertTrue("Cache should have entries", CsvUtil.getCacheSize() > 0);

        CsvUtil.clearCache();
        Assert.assertEquals("Cache should be empty after clear", 0, CsvUtil.getCacheSize());
    }

    @Test
    public void testBuildHeaders()
    {
        CsvUtil<TestEntity> util = new CsvUtil<>(TestEntity.class);
        java.lang.reflect.Field[] fields = TestEntity.class.getDeclaredFields();

        String[] headers = util.buildHeaders(fields);
        Assert.assertEquals("Should have same number of headers as fields", fields.length, headers.length);
        Assert.assertEquals("First header should be 'id'", "id", headers[0]);
        Assert.assertEquals("Second header should be 'name'", "name", headers[1]);
    }

    @Test
    public void testImportCsv_SingleRow()
    {
        CsvUtil<TestEntity> util = new CsvUtil<>(TestEntity.class);
        String csvContent = "id,name,email\n1,test user,test@example.com\n";
        java.io.InputStream inputStream = new java.io.ByteArrayInputStream(
            csvContent.getBytes(StandardCharsets.UTF_8));

        List<TestEntity> result = util.importCsv(inputStream);
        Assert.assertEquals("Should have 1 entity", 1, result.size());
        Assert.assertEquals("ID should be 1", Long.valueOf(1L), result.get(0).getId());
        Assert.assertEquals("Name should match", "test user", result.get(0).getName());
        Assert.assertEquals("Email should match", "test@example.com", result.get(0).getEmail());
    }

    @Test
    public void testImportCsv_MultipleRows()
    {
        CsvUtil<TestEntity> util = new CsvUtil<>(TestEntity.class);
        String csvContent = "id,name,email\n1,user1,user1@example.com\n2,user2,user2@example.com\n3,user3,user3@example.com\n";
        java.io.InputStream inputStream = new java.io.ByteArrayInputStream(
            csvContent.getBytes(StandardCharsets.UTF_8));

        List<TestEntity> result = util.importCsv(inputStream);
        Assert.assertEquals("Should have 3 entities", 3, result.size());
        Assert.assertEquals("First ID should be 1", Long.valueOf(1L), result.get(0).getId());
        Assert.assertEquals("Last ID should be 3", Long.valueOf(3L), result.get(2).getId());
    }

    @Test
    public void testImportCsv_EmptyStream()
    {
        CsvUtil<TestEntity> util = new CsvUtil<>(TestEntity.class);
        java.io.InputStream inputStream = new java.io.ByteArrayInputStream(new byte[0]);

        List<TestEntity> result = util.importCsv(inputStream);
        Assert.assertEquals("Should return empty list for empty stream", 0, result.size());
    }

    @Test
    public void testImportCsv_WithQuotedValues()
    {
        CsvUtil<TestEntity> util = new CsvUtil<>(TestEntity.class);
        String csvContent = "id,name,email\n1,\"hello, world\",\"test@example.com\"\n";
        java.io.InputStream inputStream = new java.io.ByteArrayInputStream(
            csvContent.getBytes(StandardCharsets.UTF_8));

        List<TestEntity> result = util.importCsv(inputStream);
        Assert.assertEquals("Should have 1 entity", 1, result.size());
        Assert.assertEquals("Name should preserve comma", "hello, world", result.get(0).getName());
    }
}
