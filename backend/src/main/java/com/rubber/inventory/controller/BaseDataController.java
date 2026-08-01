package com.rubber.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rubber.inventory.annotation.OperationLog;
import com.rubber.inventory.common.PageResult;
import com.rubber.inventory.common.Result;
import com.rubber.inventory.dto.QueryDTO;
import com.rubber.inventory.entity.*;
import com.rubber.inventory.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 基础数据管理控制器
 */
@RestController
@RequiredArgsConstructor
public class BaseDataController {

    private final MaterialCategoryMapper materialCategoryMapper;
    private final MaterialMapper materialMapper;
    private final SupplierMapper supplierMapper;
    private final ProductCategoryMapper productCategoryMapper;
    private final ProductMapper productMapper;
    private final CustomerMapper customerMapper;
    private final WarehouseMapper warehouseMapper;
    private final StorageLocationMapper storageLocationMapper;

    // ==================== 原料品类 ====================

    @GetMapping("/material-categories")
    public Result<List<MaterialCategory>> listMaterialCategories() {
        return Result.success(materialCategoryMapper.selectList(
                new LambdaQueryWrapper<MaterialCategory>()
                        .eq(MaterialCategory::getDeleted, 0)
                        .orderByAsc(MaterialCategory::getSortOrder)
        ));
    }

    @PostMapping("/material-categories")
    @OperationLog(module = "基础数据", operation = "新增原料品类")
    public Result<Void> createMaterialCategory(@RequestBody MaterialCategory category) {
        materialCategoryMapper.insert(category);
        return Result.success();
    }

    @PutMapping("/material-categories/{id}")
    @OperationLog(module = "基础数据", operation = "修改原料品类")
    public Result<Void> updateMaterialCategory(@PathVariable Long id, @RequestBody MaterialCategory category) {
        category.setId(id);
        materialCategoryMapper.updateById(category);
        return Result.success();
    }

    @DeleteMapping("/material-categories/{id}")
    @OperationLog(module = "基础数据", operation = "删除原料品类")
    public Result<Void> deleteMaterialCategory(@PathVariable Long id) {
        materialCategoryMapper.deleteById(id);
        return Result.success();
    }

    // ==================== 原料 ====================

    @GetMapping("/materials")
    public Result<PageResult<Material>> listMaterials(QueryDTO queryDTO) {
        Page<Material> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        LambdaQueryWrapper<Material> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.like(Material::getMaterialCode, queryDTO.getKeyword())
                    .or()
                    .like(Material::getMaterialName, queryDTO.getKeyword());
        }
        if (queryDTO.getCategoryId() != null) {
            wrapper.eq(Material::getCategoryId, queryDTO.getCategoryId());
        }
        if (queryDTO.getStatus() != null) {
            wrapper.eq(Material::getStatus, queryDTO.getStatus());
        }
        wrapper.eq(Material::getDeleted, 0).orderByDesc(Material::getCreateTime);
        return Result.success(PageResult.of(materialMapper.selectPage(page, wrapper)));
    }

    @GetMapping("/materials/all")
    public Result<List<Material>> listAllMaterials() {
        return Result.success(materialMapper.selectList(
                new LambdaQueryWrapper<Material>()
                        .eq(Material::getDeleted, 0)
                        .eq(Material::getStatus, 1)
        ));
    }

    @GetMapping("/materials/{id}")
    public Result<Material> getMaterial(@PathVariable Long id) {
        return Result.success(materialMapper.selectById(id));
    }

    @PostMapping("/materials")
    @OperationLog(module = "基础数据", operation = "新增原料")
    public Result<Void> createMaterial(@RequestBody Material material) {
        // 检查原料名称是否重复
        Long count = materialMapper.selectCount(
                new LambdaQueryWrapper<Material>()
                        .eq(Material::getMaterialName, material.getMaterialName())
                        .eq(Material::getDeleted, 0)
        );
        if (count > 0) {
            return Result.fail(4001, "原料名称已存在");
        }
        // 检查原料编号是否重复
        if (StringUtils.hasText(material.getMaterialCode())) {
            count = materialMapper.selectCount(
                    new LambdaQueryWrapper<Material>()
                            .eq(Material::getMaterialCode, material.getMaterialCode())
                            .eq(Material::getDeleted, 0)
            );
            if (count > 0) {
                return Result.fail(4001, "原料编号已存在");
            }
        }
        materialMapper.insert(material);
        return Result.success();
    }

    @PutMapping("/materials/{id}")
    @OperationLog(module = "基础数据", operation = "修改原料")
    public Result<Void> updateMaterial(@PathVariable Long id, @RequestBody Material material) {
        material.setId(id);
        materialMapper.updateById(material);
        return Result.success();
    }

    @DeleteMapping("/materials/{id}")
    @OperationLog(module = "基础数据", operation = "删除原料")
    public Result<Void> deleteMaterial(@PathVariable Long id) {
        materialMapper.deleteById(id);
        return Result.success();
    }

    // ==================== 供应商 ====================

    @GetMapping("/suppliers")
    public Result<PageResult<Supplier>> listSuppliers(QueryDTO queryDTO) {
        Page<Supplier> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        LambdaQueryWrapper<Supplier> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.like(Supplier::getSupplierCode, queryDTO.getKeyword())
                    .or()
                    .like(Supplier::getSupplierName, queryDTO.getKeyword());
        }
        wrapper.eq(Supplier::getDeleted, 0).orderByDesc(Supplier::getCreateTime);
        return Result.success(PageResult.of(supplierMapper.selectPage(page, wrapper)));
    }

    @GetMapping("/suppliers/all")
    public Result<List<Supplier>> listAllSuppliers() {
        return Result.success(supplierMapper.selectList(
                new LambdaQueryWrapper<Supplier>()
                        .eq(Supplier::getDeleted, 0)
                        .eq(Supplier::getStatus, 1)
        ));
    }

    @GetMapping("/suppliers/{id}")
    public Result<Supplier> getSupplier(@PathVariable Long id) {
        return Result.success(supplierMapper.selectById(id));
    }

    @PostMapping("/suppliers")
    @OperationLog(module = "基础数据", operation = "新增供应商")
    public Result<Void> createSupplier(@RequestBody Supplier supplier) {
        // 检查供应商名称是否重复
        Long count = supplierMapper.selectCount(
                new LambdaQueryWrapper<Supplier>()
                        .eq(Supplier::getSupplierName, supplier.getSupplierName())
                        .eq(Supplier::getDeleted, 0)
        );
        if (count > 0) {
            return Result.fail(4001, "供应商名称已存在");
        }
        // 检查供应商编号是否重复
        if (StringUtils.hasText(supplier.getSupplierCode())) {
            count = supplierMapper.selectCount(
                    new LambdaQueryWrapper<Supplier>()
                            .eq(Supplier::getSupplierCode, supplier.getSupplierCode())
                            .eq(Supplier::getDeleted, 0)
            );
            if (count > 0) {
                return Result.fail(4001, "供应商编号已存在");
            }
        }
        supplierMapper.insert(supplier);
        return Result.success();
    }

    @PutMapping("/suppliers/{id}")
    @OperationLog(module = "基础数据", operation = "修改供应商")
    public Result<Void> updateSupplier(@PathVariable Long id, @RequestBody Supplier supplier) {
        supplier.setId(id);
        supplierMapper.updateById(supplier);
        return Result.success();
    }

    @DeleteMapping("/suppliers/{id}")
    @OperationLog(module = "基础数据", operation = "删除供应商")
    public Result<Void> deleteSupplier(@PathVariable Long id) {
        supplierMapper.deleteById(id);
        return Result.success();
    }

    // ==================== 产品品类 ====================

    @GetMapping("/product-categories")
    public Result<List<ProductCategory>> listProductCategories() {
        return Result.success(productCategoryMapper.selectList(
                new LambdaQueryWrapper<ProductCategory>()
                        .eq(ProductCategory::getDeleted, 0)
                        .orderByAsc(ProductCategory::getSortOrder)
        ));
    }

    @PostMapping("/product-categories")
    @OperationLog(module = "基础数据", operation = "新增产品品类")
    public Result<Void> createProductCategory(@RequestBody ProductCategory category) {
        productCategoryMapper.insert(category);
        return Result.success();
    }

    @PutMapping("/product-categories/{id}")
    @OperationLog(module = "基础数据", operation = "修改产品品类")
    public Result<Void> updateProductCategory(@PathVariable Long id, @RequestBody ProductCategory category) {
        category.setId(id);
        productCategoryMapper.updateById(category);
        return Result.success();
    }

    @DeleteMapping("/product-categories/{id}")
    @OperationLog(module = "基础数据", operation = "删除产品品类")
    public Result<Void> deleteProductCategory(@PathVariable Long id) {
        productCategoryMapper.deleteById(id);
        return Result.success();
    }

    // ==================== 产品 ====================

    @GetMapping("/products")
    public Result<PageResult<Product>> listProducts(QueryDTO queryDTO) {
        Page<Product> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.like(Product::getProductCode, queryDTO.getKeyword())
                    .or()
                    .like(Product::getProductName, queryDTO.getKeyword());
        }
        if (queryDTO.getCategoryId() != null) {
            wrapper.eq(Product::getCategoryId, queryDTO.getCategoryId());
        }
        wrapper.eq(Product::getDeleted, 0).orderByDesc(Product::getCreateTime);
        return Result.success(PageResult.of(productMapper.selectPage(page, wrapper)));
    }

    @GetMapping("/products/all")
    public Result<List<Product>> listAllProducts() {
        return Result.success(productMapper.selectList(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getDeleted, 0)
                        .eq(Product::getStatus, 1)
        ));
    }

    @GetMapping("/products/{id}")
    public Result<Product> getProduct(@PathVariable Long id) {
        return Result.success(productMapper.selectById(id));
    }

    @PostMapping("/products")
    @OperationLog(module = "基础数据", operation = "新增产品")
    public Result<Void> createProduct(@RequestBody Product product) {
        // 检查产品名称是否重复
        Long count = productMapper.selectCount(
                new LambdaQueryWrapper<Product>()
                        .eq(Product::getProductName, product.getProductName())
                        .eq(Product::getDeleted, 0)
        );
        if (count > 0) {
            return Result.fail(4001, "产品名称已存在");
        }
        // 检查产品编号是否重复
        if (StringUtils.hasText(product.getProductCode())) {
            count = productMapper.selectCount(
                    new LambdaQueryWrapper<Product>()
                            .eq(Product::getProductCode, product.getProductCode())
                            .eq(Product::getDeleted, 0)
            );
            if (count > 0) {
                return Result.fail(4001, "产品编号已存在");
            }
        }
        productMapper.insert(product);
        return Result.success();
    }

    @PutMapping("/products/{id}")
    @OperationLog(module = "基础数据", operation = "修改产品")
    public Result<Void> updateProduct(@PathVariable Long id, @RequestBody Product product) {
        product.setId(id);
        productMapper.updateById(product);
        return Result.success();
    }

    @DeleteMapping("/products/{id}")
    @OperationLog(module = "基础数据", operation = "删除产品")
    public Result<Void> deleteProduct(@PathVariable Long id) {
        productMapper.deleteById(id);
        return Result.success();
    }

    // ==================== 客户 ====================

    @GetMapping("/customers")
    public Result<PageResult<Customer>> listCustomers(QueryDTO queryDTO) {
        Page<Customer> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        LambdaQueryWrapper<Customer> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.like(Customer::getCustomerCode, queryDTO.getKeyword())
                    .or()
                    .like(Customer::getCustomerName, queryDTO.getKeyword());
        }
        wrapper.eq(Customer::getDeleted, 0).orderByDesc(Customer::getCreateTime);
        return Result.success(PageResult.of(customerMapper.selectPage(page, wrapper)));
    }

    @GetMapping("/customers/all")
    public Result<List<Customer>> listAllCustomers() {
        return Result.success(customerMapper.selectList(
                new LambdaQueryWrapper<Customer>()
                        .eq(Customer::getDeleted, 0)
                        .eq(Customer::getStatus, 1)
        ));
    }

    @GetMapping("/customers/{id}")
    public Result<Customer> getCustomer(@PathVariable Long id) {
        return Result.success(customerMapper.selectById(id));
    }

    @PostMapping("/customers")
    @OperationLog(module = "基础数据", operation = "新增客户")
    public Result<Void> createCustomer(@RequestBody Customer customer) {
        // 检查客户名称是否重复
        Long count = customerMapper.selectCount(
                new LambdaQueryWrapper<Customer>()
                        .eq(Customer::getCustomerName, customer.getCustomerName())
                        .eq(Customer::getDeleted, 0)
        );
        if (count > 0) {
            return Result.fail(4001, "客户名称已存在");
        }
        // 检查客户编号是否重复
        if (StringUtils.hasText(customer.getCustomerCode())) {
            count = customerMapper.selectCount(
                    new LambdaQueryWrapper<Customer>()
                            .eq(Customer::getCustomerCode, customer.getCustomerCode())
                            .eq(Customer::getDeleted, 0)
            );
            if (count > 0) {
                return Result.fail(4001, "客户编号已存在");
            }
        }
        customerMapper.insert(customer);
        return Result.success();
    }

    @PutMapping("/customers/{id}")
    @OperationLog(module = "基础数据", operation = "修改客户")
    public Result<Void> updateCustomer(@PathVariable Long id, @RequestBody Customer customer) {
        customer.setId(id);
        customerMapper.updateById(customer);
        return Result.success();
    }

    @DeleteMapping("/customers/{id}")
    @OperationLog(module = "基础数据", operation = "删除客户")
    public Result<Void> deleteCustomer(@PathVariable Long id) {
        customerMapper.deleteById(id);
        return Result.success();
    }

    // ==================== 仓库 ====================

    @GetMapping("/warehouses")
    public Result<PageResult<Warehouse>> listWarehouses(QueryDTO queryDTO) {
        Page<Warehouse> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        LambdaQueryWrapper<Warehouse> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(queryDTO.getKeyword())) {
            wrapper.like(Warehouse::getWarehouseCode, queryDTO.getKeyword())
                    .or()
                    .like(Warehouse::getWarehouseName, queryDTO.getKeyword());
        }
        wrapper.eq(Warehouse::getDeleted, 0).orderByDesc(Warehouse::getCreateTime);
        return Result.success(PageResult.of(warehouseMapper.selectPage(page, wrapper)));
    }

    @GetMapping("/warehouses/all")
    public Result<List<Warehouse>> listAllWarehouses() {
        return Result.success(warehouseMapper.selectList(
                new LambdaQueryWrapper<Warehouse>()
                        .eq(Warehouse::getDeleted, 0)
                        .eq(Warehouse::getStatus, 1)
        ));
    }

    @GetMapping("/warehouses/{id}")
    public Result<Warehouse> getWarehouse(@PathVariable Long id) {
        return Result.success(warehouseMapper.selectById(id));
    }

    @PostMapping("/warehouses")
    @OperationLog(module = "基础数据", operation = "新增仓库")
    public Result<Void> createWarehouse(@RequestBody Warehouse warehouse) {
        // 检查仓库名称是否重复
        Long count = warehouseMapper.selectCount(
                new LambdaQueryWrapper<Warehouse>()
                        .eq(Warehouse::getWarehouseName, warehouse.getWarehouseName())
                        .eq(Warehouse::getDeleted, 0)
        );
        if (count > 0) {
            return Result.fail(4001, "仓库名称已存在");
        }
        // 检查仓库编号是否重复
        if (StringUtils.hasText(warehouse.getWarehouseCode())) {
            count = warehouseMapper.selectCount(
                    new LambdaQueryWrapper<Warehouse>()
                            .eq(Warehouse::getWarehouseCode, warehouse.getWarehouseCode())
                            .eq(Warehouse::getDeleted, 0)
            );
            if (count > 0) {
                return Result.fail(4001, "仓库编号已存在");
            }
        }
        warehouseMapper.insert(warehouse);
        return Result.success();
    }

    @PutMapping("/warehouses/{id}")
    @OperationLog(module = "基础数据", operation = "修改仓库")
    public Result<Void> updateWarehouse(@PathVariable Long id, @RequestBody Warehouse warehouse) {
        warehouse.setId(id);
        warehouseMapper.updateById(warehouse);
        return Result.success();
    }

    @DeleteMapping("/warehouses/{id}")
    @OperationLog(module = "基础数据", operation = "删除仓库")
    public Result<Void> deleteWarehouse(@PathVariable Long id) {
        warehouseMapper.deleteById(id);
        return Result.success();
    }

    @GetMapping("/warehouses/{id}/locations")
    public Result<List<StorageLocation>> listLocations(@PathVariable Long id) {
        return Result.success(storageLocationMapper.selectList(
                new LambdaQueryWrapper<StorageLocation>()
                        .eq(StorageLocation::getWarehouseId, id)
                        .eq(StorageLocation::getDeleted, 0)
        ));
    }

    @PostMapping("/warehouses/{id}/locations")
    @OperationLog(module = "基础数据", operation = "新增库位")
    public Result<Void> createLocation(@PathVariable Long id, @RequestBody StorageLocation location) {
        location.setWarehouseId(id);
        storageLocationMapper.insert(location);
        return Result.success();
    }
}
