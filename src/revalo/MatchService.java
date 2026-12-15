package revalo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import revalo.model.Listing;

/** Finds compatible stock and chooses the lowest-cost available supplier combination. */
public class MatchService {
    public List<SupplierMatch> match(List<Listing> listings,BigDecimal required,String quality,String destinationCity){
        List<Listing> suitable=listings.stream()
                .filter(x->quality.isBlank()||x.getQuality().equalsIgnoreCase(quality))
                .sorted(Comparator.comparing(x -> x.getPrice().add(TransportService.transportPerTonne(
                        TransportService.distanceKm(x.getCity(), destinationCity)))))
                .collect(Collectors.toList());
        List<SupplierMatch> allocations=new ArrayList<>();
        BigDecimal left=required;
        for(Listing listing:suitable){
            if(left.signum()<=0)break;
            BigDecimal amount=listing.getQuantity().min(left);
            BigDecimal distanceKm=TransportService.distanceKm(listing.getCity(),destinationCity);
            BigDecimal transportPerTonne=TransportService.transportPerTonne(distanceKm);
            allocations.add(new SupplierMatch(listing,amount,transportPerTonne,distanceKm));
            left=left.subtract(amount);
        }
        if(left.signum()>0)return List.of();
        Collections.sort(allocations);
        return allocations;
    }
}
