package com.delivery.verify.repo;

import com.delivery.verify.model.ProductPackage;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PackageRepository extends MongoRepository<ProductPackage, String> {
    List<ProductPackage> findBySellerUsernameOrderByCreatedAtDesc(String sellerUsername);
}
